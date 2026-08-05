package com.yodo1.mas.reactnative;

import android.view.Gravity;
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
import com.yodo1.mas.banner.Yodo1MasBannerAdListener;
import com.yodo1.mas.banner.Yodo1MasBannerAdRevenueListener;
import com.yodo1.mas.banner.Yodo1MasBannerAdSize;
import com.yodo1.mas.banner.Yodo1MasBannerAdView;
import com.yodo1.mas.error.Yodo1MasError;

/**
 * Hosts a {@link Yodo1MasBannerAdView} as an ordinary React Native view.
 *
 * <p>Because MAS exposes its banner as a plain {@code FrameLayout}, the banner
 * can live anywhere in the React tree — inside a scroll view, a flex row, an
 * animated container — rather than being pinned to a fixed screen edge. The
 * only thing the JS side needs from us is an honest report of how much space
 * the slot occupies, which is what {@code topAdSizeChange} carries.
 */
public class Yodo1MasBannerView extends FrameLayout implements Yodo1MasInitState.Listener {

  static final String EVENT_SIZE_CHANGE = "topAdSizeChange";
  static final String EVENT_LOADED = "topAdLoaded";
  static final String EVENT_FAILED_TO_LOAD = "topAdFailedToLoad";
  static final String EVENT_OPENED = "topAdOpened";
  static final String EVENT_FAILED_TO_OPEN = "topAdFailedToOpen";
  static final String EVENT_CLOSED = "topAdClosed";
  static final String EVENT_REVENUE_PAID = "topAdRevenuePaid";

  private final ThemedReactContext reactContext;

  @Nullable private Yodo1MasBannerAdView adView;

  private String sizeName = Yodo1MasBannerSizes.BANNER;
  private String placement = "";
  @Nullable private String customData;
  private boolean autoLoad = true;

  private boolean propsDirty = true;
  private boolean awaitingInit = false;
  private boolean destroyed = false;

  private double reportedWidthDp = -1;
  private double reportedHeightDp = -1;

  /**
   * React Native does not run the Android layout pass for views it owns, so a
   * {@code requestLayout} coming from the ad view would otherwise be dropped
   * and the banner would render at zero size.
   */
  private final Runnable measureAndLayout =
      new Runnable() {
        @Override
        public void run() {
          measure(
              MeasureSpec.makeMeasureSpec(getWidth(), MeasureSpec.EXACTLY),
              MeasureSpec.makeMeasureSpec(getHeight(), MeasureSpec.EXACTLY));
          layout(getLeft(), getTop(), getRight(), getBottom());
          reportMeasuredSize();
        }
      };

  public Yodo1MasBannerView(@NonNull ThemedReactContext context) {
    super(context);
    this.reactContext = context;
  }

  @Override
  public void requestLayout() {
    super.requestLayout();
    post(measureAndLayout);
  }

  // --- props ---------------------------------------------------------------

  void setSizeName(@Nullable String value) {
    String next = value == null ? Yodo1MasBannerSizes.BANNER : value;
    if (!next.equals(sizeName)) {
      sizeName = next;
      propsDirty = true;
    }
  }

  void setPlacement(@Nullable String value) {
    String next = value == null ? "" : value;
    if (!next.equals(placement)) {
      placement = next;
      propsDirty = true;
    }
  }

  void setCustomData(@Nullable String value) {
    if (value == null ? customData != null : !value.equals(customData)) {
      customData = value;
      propsDirty = true;
    }
  }

  void setAutoLoad(boolean value) {
    if (value != autoLoad) {
      autoLoad = value;
      propsDirty = true;
    }
  }

  /**
   * Applies a batch of prop updates in one go. Called after React has finished
   * setting props so that a size change and a placement change in the same
   * render only rebuild the ad view once.
   */
  void commitProps() {
    if (!propsDirty || destroyed) return;
    propsDirty = false;

    rebuildAdView();
    emitExpectedSize();

    if (autoLoad) {
      loadAd();
    }
  }

  // --- ad lifecycle --------------------------------------------------------

  void loadAd() {
    if (destroyed) return;
    if (adView == null) {
      rebuildAdView();
    }
    if (Yodo1MasInitState.isInitialized()) {
      awaitingInit = false;
      Yodo1MasBannerAdView view = adView;
      if (view != null) view.loadAd();
      return;
    }
    if (!awaitingInit) {
      awaitingInit = true;
      Yodo1MasInitState.awaitInitialization(this);
    }
  }

  @Override
  public void onMasInitialized() {
    awaitingInit = false;
    post(
        () -> {
          if (destroyed) return;
          Yodo1MasBannerAdView view = adView;
          if (view != null) view.loadAd();
        });
  }

  void destroyAd() {
    awaitingInit = false;
    Yodo1MasInitState.cancel(this);
    if (adView != null) {
      try {
        adView.destroy();
      } catch (Throwable ignored) {
        // MAS throws if the SDK was never initialized; nothing to release then.
      }
      removeView(adView);
      adView = null;
    }
  }

  /** Called from the view manager when React drops this view for good. */
  void onDrop() {
    destroyAd();
    destroyed = true;
    removeCallbacks(measureAndLayout);
  }

  private void rebuildAdView() {
    destroyAd();
    if (destroyed) return;

    Yodo1MasBannerAdSize masSize = Yodo1MasBannerSizes.toMasSize(sizeName);

    Yodo1MasBannerAdView view = new Yodo1MasBannerAdView(reactContext);
    view.setAdSize(masSize);
    if (!placement.isEmpty()) {
      view.setAdPlacement(placement);
    }
    if (customData != null) {
      view.setAdCustomData(customData);
    }
    view.setAdListener(bannerListener);
    view.setAdRevenueListener(revenueListener);

    LayoutParams params =
        new LayoutParams(
            Yodo1MasBannerSizes.isFluid(sizeName)
                ? LayoutParams.MATCH_PARENT
                : LayoutParams.WRAP_CONTENT,
            LayoutParams.WRAP_CONTENT,
            Gravity.CENTER);
    addView(view, params);
    adView = view;
  }

  // --- size reporting ------------------------------------------------------

  /**
   * Publishes the slot size before any ad exists, so the surrounding layout
   * settles immediately instead of jumping when the network fills.
   */
  private void emitExpectedSize() {
    double containerWidthDp = getWidth() > 0 ? PixelUtil.toDIPFromPixel(getWidth()) : 0;
    double[] size = Yodo1MasBannerSizes.expectedSizeDp(reactContext, sizeName, containerWidthDp);
    emitSize(size[0], size[1]);
  }

  /** Publishes the real size once a network has laid its creative out. */
  private void reportMeasuredSize() {
    View child = getChildCount() > 0 ? getChildAt(0) : null;
    if (child == null) return;

    int widthPx = child.getMeasuredWidth();
    int heightPx = child.getMeasuredHeight();
    if (widthPx <= 0 || heightPx <= 0) return;

    emitSize(PixelUtil.toDIPFromPixel(widthPx), PixelUtil.toDIPFromPixel(heightPx));
  }

  private void emitSize(double widthDp, double heightDp) {
    if (widthDp == reportedWidthDp && heightDp == reportedHeightDp) return;
    reportedWidthDp = widthDp;
    reportedHeightDp = heightDp;

    WritableMap payload = Arguments.createMap();
    payload.putDouble("width", widthDp);
    payload.putDouble("height", heightDp);
    emit(EVENT_SIZE_CHANGE, payload);
  }

  // --- events --------------------------------------------------------------

  private WritableMap basePayload() {
    WritableMap payload = Arguments.createMap();
    payload.putString("placement", placement);
    return payload;
  }

  private WritableMap errorPayload(@Nullable Yodo1MasError error) {
    WritableMap payload = basePayload();
    payload.putDouble("code", error == null ? 0 : error.getCode());
    payload.putString("message", error == null ? "Unknown error" : error.getMessage());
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

  private final Yodo1MasBannerAdListener bannerListener =
      new Yodo1MasBannerAdListener() {
        @Override
        public void onBannerAdLoaded(Yodo1MasBannerAdView ad) {
          post(Yodo1MasBannerView.this::reportMeasuredSize);

          WritableMap payload = basePayload();
          payload.putDouble("width", reportedWidthDp);
          payload.putDouble("height", reportedHeightDp);
          emit(EVENT_LOADED, payload);
        }

        @Override
        public void onBannerAdFailedToLoad(Yodo1MasBannerAdView ad, @NonNull Yodo1MasError error) {
          emit(EVENT_FAILED_TO_LOAD, errorPayload(error));
        }

        @Override
        public void onBannerAdOpened(Yodo1MasBannerAdView ad) {
          emit(EVENT_OPENED, basePayload());
        }

        @Override
        public void onBannerAdFailedToOpen(Yodo1MasBannerAdView ad, @NonNull Yodo1MasError error) {
          emit(EVENT_FAILED_TO_OPEN, errorPayload(error));
        }

        @Override
        public void onBannerAdClosed(Yodo1MasBannerAdView ad) {
          emit(EVENT_CLOSED, basePayload());
        }
      };

  private final Yodo1MasBannerAdRevenueListener revenueListener =
      new Yodo1MasBannerAdRevenueListener() {
        @Override
        public void onBannerAdPayRevenue(Yodo1MasBannerAdView ad, @Nullable Yodo1MasAdValue value) {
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
