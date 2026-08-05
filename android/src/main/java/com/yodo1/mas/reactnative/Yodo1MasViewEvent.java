package com.yodo1.mas.reactnative;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.facebook.react.bridge.WritableMap;
import com.facebook.react.uimanager.events.Event;

/** Generic direct event carrier for {@link Yodo1MasBannerView}. */
final class Yodo1MasViewEvent extends Event<Yodo1MasViewEvent> {

  private final String eventName;
  private final WritableMap payload;

  Yodo1MasViewEvent(int surfaceId, int viewTag, @NonNull String eventName, @Nullable WritableMap payload) {
    super(surfaceId, viewTag);
    this.eventName = eventName;
    this.payload = payload;
  }

  @NonNull
  @Override
  public String getEventName() {
    return eventName;
  }

  @Nullable
  @Override
  protected WritableMap getEventData() {
    return payload;
  }
}
