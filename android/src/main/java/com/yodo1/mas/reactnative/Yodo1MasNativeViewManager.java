package com.yodo1.mas.reactnative;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.facebook.react.common.MapBuilder;
import com.facebook.react.module.annotations.ReactModule;
import com.facebook.react.uimanager.ThemedReactContext;
import com.facebook.react.uimanager.ViewGroupManager;
import com.facebook.react.uimanager.ViewManagerDelegate;
import com.facebook.react.viewmanagers.Yodo1MasNativeViewManagerDelegate;
import com.facebook.react.viewmanagers.Yodo1MasNativeViewManagerInterface;

import java.util.Map;

@ReactModule(name = Yodo1MasNativeViewManager.NAME)
public class Yodo1MasNativeViewManager extends ViewGroupManager<Yodo1MasNativeView>
    implements Yodo1MasNativeViewManagerInterface<Yodo1MasNativeView> {

  public static final String NAME = "Yodo1MasNativeView";

  private final ViewManagerDelegate<Yodo1MasNativeView> delegate =
      new Yodo1MasNativeViewManagerDelegate<>(this);

  @Nullable
  @Override
  protected ViewManagerDelegate<Yodo1MasNativeView> getDelegate() {
    return delegate;
  }

  @NonNull
  @Override
  public String getName() {
    return NAME;
  }

  @NonNull
  @Override
  protected Yodo1MasNativeView createViewInstance(@NonNull ThemedReactContext context) {
    return new Yodo1MasNativeView(context);
  }

  /** The MAS ad view measures and positions itself; React must not fight it. */
  @Override
  public boolean needsCustomLayoutForChildren() {
    return true;
  }

  @Override
  protected void onAfterUpdateTransaction(@NonNull Yodo1MasNativeView view) {
    super.onAfterUpdateTransaction(view);
    view.commitProps();
  }

  @Override
  public void onDropViewInstance(@NonNull Yodo1MasNativeView view) {
    view.onDrop();
    super.onDropViewInstance(view);
  }

  // --- props ---------------------------------------------------------------

  @Override
  public void setPlacement(Yodo1MasNativeView view, @Nullable String value) {
    view.setPlacement(value);
  }

  @Override
  public void setCustomData(Yodo1MasNativeView view, @Nullable String value) {
    view.setCustomData(value);
  }

  @Override
  public void setAdBackgroundColor(Yodo1MasNativeView view, @Nullable Integer value) {
    view.setAdBackgroundColor(value);
  }

  @Override
  public void setAutoLoad(Yodo1MasNativeView view, boolean value) {
    view.setAutoLoad(value);
  }

  // --- commands ------------------------------------------------------------

  @Override
  public void loadAd(Yodo1MasNativeView view) {
    view.loadAd();
  }

  @Override
  public void destroyAd(Yodo1MasNativeView view) {
    view.destroyAd();
  }

  // --- events --------------------------------------------------------------

  @Nullable
  @Override
  public Map<String, Object> getExportedCustomDirectEventTypeConstants() {
    return MapBuilder.<String, Object>of(
        Yodo1MasNativeView.EVENT_LOADED, MapBuilder.of("registrationName", "onAdLoaded"),
        Yodo1MasNativeView.EVENT_FAILED_TO_LOAD,
            MapBuilder.of("registrationName", "onAdFailedToLoad"),
        Yodo1MasNativeView.EVENT_CLICKED, MapBuilder.of("registrationName", "onAdClicked"),
        Yodo1MasNativeView.EVENT_REVENUE_PAID,
            MapBuilder.of("registrationName", "onAdRevenuePaid"));
  }
}
