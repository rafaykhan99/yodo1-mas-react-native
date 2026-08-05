package com.yodo1.mas.reactnative;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.facebook.react.common.MapBuilder;
import com.facebook.react.module.annotations.ReactModule;
import com.facebook.react.uimanager.ThemedReactContext;
import com.facebook.react.uimanager.ViewGroupManager;
import com.facebook.react.uimanager.ViewManagerDelegate;
import com.facebook.react.viewmanagers.Yodo1MasBannerViewManagerDelegate;
import com.facebook.react.viewmanagers.Yodo1MasBannerViewManagerInterface;

import java.util.Map;

@ReactModule(name = Yodo1MasBannerViewManager.NAME)
public class Yodo1MasBannerViewManager extends ViewGroupManager<Yodo1MasBannerView>
    implements Yodo1MasBannerViewManagerInterface<Yodo1MasBannerView> {

  public static final String NAME = "Yodo1MasBannerView";

  private final ViewManagerDelegate<Yodo1MasBannerView> delegate =
      new Yodo1MasBannerViewManagerDelegate<>(this);

  @Nullable
  @Override
  protected ViewManagerDelegate<Yodo1MasBannerView> getDelegate() {
    return delegate;
  }

  @NonNull
  @Override
  public String getName() {
    return NAME;
  }

  @NonNull
  @Override
  protected Yodo1MasBannerView createViewInstance(@NonNull ThemedReactContext context) {
    return new Yodo1MasBannerView(context);
  }

  /** The MAS ad view measures and positions itself; React must not fight it. */
  @Override
  public boolean needsCustomLayoutForChildren() {
    return true;
  }

  @Override
  protected void onAfterUpdateTransaction(@NonNull Yodo1MasBannerView view) {
    super.onAfterUpdateTransaction(view);
    view.commitProps();
  }

  @Override
  public void onDropViewInstance(@NonNull Yodo1MasBannerView view) {
    view.onDrop();
    super.onDropViewInstance(view);
  }

  // --- props ---------------------------------------------------------------

  @Override
  public void setSize(Yodo1MasBannerView view, @Nullable String value) {
    view.setSizeName(value);
  }

  @Override
  public void setPlacement(Yodo1MasBannerView view, @Nullable String value) {
    view.setPlacement(value);
  }

  @Override
  public void setCustomData(Yodo1MasBannerView view, @Nullable String value) {
    view.setCustomData(value);
  }

  @Override
  public void setAutoLoad(Yodo1MasBannerView view, boolean value) {
    view.setAutoLoad(value);
  }

  // --- commands ------------------------------------------------------------

  @Override
  public void loadAd(Yodo1MasBannerView view) {
    view.loadAd();
  }

  @Override
  public void destroyAd(Yodo1MasBannerView view) {
    view.destroyAd();
  }

  // ViewManager#receiveCommand already routes through getDelegate().

  // --- events --------------------------------------------------------------

  @Nullable
  @Override
  public Map<String, Object> getExportedCustomDirectEventTypeConstants() {
    return MapBuilder.<String, Object>builder()
        .put(Yodo1MasBannerView.EVENT_SIZE_CHANGE, MapBuilder.of("registrationName", "onAdSizeChange"))
        .put(Yodo1MasBannerView.EVENT_LOADED, MapBuilder.of("registrationName", "onAdLoaded"))
        .put(
            Yodo1MasBannerView.EVENT_FAILED_TO_LOAD,
            MapBuilder.of("registrationName", "onAdFailedToLoad"))
        .put(Yodo1MasBannerView.EVENT_OPENED, MapBuilder.of("registrationName", "onAdOpened"))
        .put(
            Yodo1MasBannerView.EVENT_FAILED_TO_OPEN,
            MapBuilder.of("registrationName", "onAdFailedToOpen"))
        .put(Yodo1MasBannerView.EVENT_CLOSED, MapBuilder.of("registrationName", "onAdClosed"))
        .put(
            Yodo1MasBannerView.EVENT_REVENUE_PAID,
            MapBuilder.of("registrationName", "onAdRevenuePaid"))
        .build();
  }
}
