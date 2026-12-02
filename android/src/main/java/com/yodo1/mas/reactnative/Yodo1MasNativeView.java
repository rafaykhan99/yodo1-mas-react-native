package com.yodo1.mas.reactnative;

import android.app.Activity;
import android.view.View;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.facebook.react.bridge.Arguments;
import com.facebook.react.bridge.ReactContext;
import com.facebook.react.bridge.WritableMap;
import com.facebook.react.uimanager.PixelUtil;
import com.facebook.react.uimanager.ThemedReactContext;
import com.facebook.react.uimanager.UIManagerHelper;
import com.facebook.react.uimanager.events.EventDispatcher;
import com.yodo1.mas.ad.Yodo1MasAdValue;
import com.yodo1.mas.error.Yodo1MasError;
import com.yodo1.mas.nativeads.Yodo1MasNativeAdListener;
import com.yodo1.mas.nativeads.Yodo1MasNativeAdRevenueListener;
import com.yodo1.mas.nativeads.Yodo1MasNativeAdView;

/**
 * Hosts a {@link Yodo1MasNativeAdView} as an ordinary React Native view.
 *
 * <p>MAS native ads are template based: at {@code loadAd()} time the SDK reads
 * the ad view's {@code LayoutParams} width and height in pixels and hands them
 * to the mediated network, which lays its small or medium template out to
 * fit. So unlike the banner, this view cannot request an ad until React has
 * given it a size — loads are parked until the first non-zero layout.
 *
 * <p>Two SDK behaviours shape the rest:
 *
 * <ul>
 *   <li>{@code loadAd()} walks the view's context chain looking for an {@link
 *       Activity} and silently does nothing if it finds none. A {@link
 *       ThemedReactContext} does not reliably wrap one, so the ad view is
 *       always built with the current Activity.
 *   <li>{@code loadAd()} is one-shot per ad view instance. Reloading therefore
 *       means building a fresh ad view.
 * </ul>
 */
public class Yodo1MasNativeView extends FrameLayout implements Yodo1MasInitState.Listener {

  static final String EVENT_LOADED = "topAdLoaded";
  static final String EVENT_FAILED_TO_LOAD = "topAdFailedToLoad";
  static final String EVENT_CLICKED = "topAdClicked";
  static final String EVENT_REVENUE_PAID = "topAdRevenuePaid";

  /** Reported when there is no foreground Activity to load into. */
  static final int ERROR_NO_ACTIVITY = -1;

  private final ThemedReactContext reactContext;

  @Nullable private Yodo1MasNativeAdView adView;

  private String placement = "";
  @Nullable private String customData;
  @Nullable private Integer adBackgroundColor;
  private boolean autoLoad = true;

  private boolean requestDirty = true;
  private boolean pendingLoad = false;
  private boolean awaitingInit = false;
  private boolean destroyed = false;

  /**
   * React Native does not run the Android layout pass for views it owns, so a
   * {@code requestLayout} from the ad view (for instance when the network
   * inflates its template) would otherwise be dropped and the creative would
   * render at zero size.
   */
  private final Runnable measureAndLayout =
      new Runnable() {
        @Override
        public void run() {
          measure(
              MeasureSpec.makeMeasureSpec(getWidth(), MeasureSpec.EXACTLY),
              MeasureSpec.makeMeasureSpec(getHeight(), MeasureSpec.EXACTLY));
          layout(getLeft(), getTop(), getRight(), getBottom());
        }
      };

  public Yodo1MasNativeView(@NonNull ThemedReactContext context) {
    super(context);
    this.reactContext = context;
  }

  @Override
  public void requestLayout() {
    super.requestLayout();
    post(measureAndLayout);
  }

  @Override
  protected void onSizeChanged(int w, int h, int oldw, int oldh) {
    super.onSizeChanged(w, h, oldw, oldh);
    Yodo1MasNativeAdView view = adView;
    if (view != null) {
      LayoutParams params = (LayoutParams) view.getLayoutParams();
      params.width = w;
      params.height = h;
      view.setLayoutParams(params);
    }
    tryLoad();
  }

  // --- props ---------------------------------------------------------------

  void setPlacement(@Nullable String value) {
    String next = value == null ? "" : value;
    if (!next.equals(placement)) {
      placement = next;
      requestDirty = true;
    }
  }

  void setCustomData(@Nullable String value) {
    if (value == null ? customData != null : !value.equals(customData)) {
      customData = value;
      requestDirty = true;
    }
  }

  void setAdBackgroundColor(@Nullable Integer value) {
    if (value == null ? adBackgroundColor == null : value.equals(adBackgroundColor)) return;
    adBackgroundColor = value;
    // Applied in place: the colour is a paint property, not part of the request.
    Yodo1MasNativeAdView view = adView;
    if (view != null) applyBackgroundColor(view);
  }

  void setAutoLoad(boolean value) {
    if (value != autoLoad) {
      autoLoad = value;
      requestDirty = true;
    }
  }

  /**
   * Applies a batch of prop updates in one go, so that a placement change and a
   * custom data change in the same render only request one ad.
   */
  void commitProps() {
    if (!requestDirty || destroyed) return;
    requestDirty = false;
    if (autoLoad) {
      loadAd();
    }
  }

  // --- ad lifecycle --------------------------------------------------------

  /** Requests a fresh ad, replacing any current one, once the view has a size. */
  void loadAd() {
    if (destroyed) return;
    pendingLoad = true;
    tryLoad();
  }

  private void tryLoad() {
    if (!pendingLoad || destroyed) return;
    if (getWidth() <= 0 || getHeight() <= 0) return; // onSizeChanged retries

    if (!Yodo1MasInitState.isInitialized()) {
      if (!awaitingInit) {
        awaitingInit = true;
        Yodo1MasInitState.awaitInitialization(this);
      }
      return;
    }

    pendingLoad = false;

    Activity activity = reactContext.getCurrentActivity();
    if (activity == null) {
      WritableMap payload = basePayload();
      payload.putDouble("code", ERROR_NO_ACTIVITY);
      payload.putString("message", "No foreground Activity to load the native ad into");
      emit(EVENT_FAILED_TO_LOAD, payload);
      return;
    }

    Yodo1MasNativeAdView view = buildAdView(activity);
    view.loadAd();
  }

  @Override
  public void onMasInitialized() {
    awaitingInit = false;
    post(this::tryLoad);
  }

  void destroyAd() {
    pendingLoad = false;
    releaseAdView();
  }

  /** Called from the view manager when React drops this view for good. */
  void onDrop() {
    destroyAd();
    destroyed = true;
    removeCallbacks(measureAndLayout);
  }

  private void releaseAdView() {
    awaitingInit = false;
    Yodo1MasInitState.cancel(this);
    Yodo1MasNativeAdView view = adView;
    if (view == null) return;
    adView = null;
    view.setAdListener(null);
    view.setAdRevenueListener(null);
    try {
      view.destroy();
    } catch (Throwable ignored) {
      // MAS throws if the SDK was never initialized; nothing to release then.
    }
    removeView(view);
  }

  private Yodo1MasNativeAdView buildAdView(@NonNull Activity activity) {
    releaseAdView();

    Yodo1MasNativeAdView view = new Yodo1MasNativeAdView(activity);
    if (!placement.isEmpty()) {
      view.setAdPlacement(placement);
    }
    if (customData != null) {
      view.setAdCustomData(customData);
    }
    applyBackgroundColor(view);
    view.setAdListener(adListener);
    view.setAdRevenueListener(revenueListener);

    // Exact pixel dimensions, not MATCH_PARENT: the SDK forwards these numbers
    // to the network as the container size its template must fit.
    addView(view, new LayoutParams(getWidth(), getHeight()));
    adView = view;
    return view;
  }

  private void applyBackgroundColor(@NonNull Yodo1MasNativeAdView view) {
    // MAS takes a string for Color.parseColor (#AARRGGBB keeps the alpha);
    // null leaves the SDK default, which is transparent.
    Integer color = adBackgroundColor;
    view.setAdBackgroundColor(color == null ? null : String.format("#%08X", color));
  }

  // --- events --------------------------------------------------------------

  private WritableMap basePayload() {
    WritableMap payload = Arguments.createMap();
    payload.putString("placement", placement);
    return payload;
  }

  private void emit(@NonNull String eventName, @Nullable WritableMap payload) {
    int viewTag = getId();
    if (viewTag == View.NO_ID) return;

    ReactContext context = UIManagerHelper.getReactContext(this);
    EventDispatcher dispatcher = UIManagerHelper.getEventDispatcherForReactTag(context, viewTag);
    if (dispatcher == null) return;

    dispatcher.dispatchEvent(
        new Yodo1MasViewEvent(UIManagerHelper.getSurfaceId(this), viewTag, eventName, payload));
  }

  private final Yodo1MasNativeAdListener adListener =
      new Yodo1MasNativeAdListener() {
        @Override
        public void onNativeAdLoaded(Yodo1MasNativeAdView ad) {
          post(measureAndLayout);

          WritableMap payload = basePayload();
          payload.putDouble("width", PixelUtil.toDIPFromPixel(getWidth()));
          payload.putDouble("height", PixelUtil.toDIPFromPixel(getHeight()));
          emit(EVENT_LOADED, payload);
        }

        @Override
        public void onNativeAdFailedToLoad(Yodo1MasNativeAdView ad, @NonNull Yodo1MasError error) {
          WritableMap payload = basePayload();
          payload.putDouble("code", error.getCode());
          String message = error.getMessage();
          payload.putString("message", message == null ? "Unknown error" : message);
          emit(EVENT_FAILED_TO_LOAD, payload);
        }

        // Deliberately no @Override: the listener only gained this (as a default
        // method) in MAS 4.18.2. On older SDKs it is simply never called, so the
        // plugin compiles against either and reports clicks where it can.
        public void onNativeAdClicked(Yodo1MasNativeAdView ad) {
          emit(EVENT_CLICKED, basePayload());
        }
      };

  private final Yodo1MasNativeAdRevenueListener revenueListener =
      new Yodo1MasNativeAdRevenueListener() {
        // Sic: the SDK interface spells it "Natived".
        @Override
        public void onNativedAdPayRevenue(Yodo1MasNativeAdView ad, @Nullable Yodo1MasAdValue value) {
          WritableMap payload = basePayload();
          payload.putDouble("revenue", value == null ? 0 : value.getRevenue());
          payload.putString("currency", value == null ? "" : nullToEmpty(value.getCurrency()));
          payload.putString(
              "precision", value == null ? "" : nullToEmpty(value.getRevenuePrecision()));
          payload.putString("network", value == null ? "" : nullToEmpty(value.getNetworkName()));
          emit(EVENT_REVENUE_PAID, payload);
        }
      };

  private static String nullToEmpty(@Nullable String value) {
    return value == null ? "" : value;
  }
}
