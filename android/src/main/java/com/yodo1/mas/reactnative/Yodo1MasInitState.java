package com.yodo1.mas.reactnative;

import androidx.annotation.NonNull;

import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * MAS rejects every ad request made before {@code initMas} succeeds. Banner
 * views can mount long before (or after) that happens, so they park themselves
 * here and are released the moment the SDK is ready — which is what lets a
 * {@code <Yodo1MasBanner />} be rendered without the app first having to
 * sequence its mount against initialization.
 */
final class Yodo1MasInitState {

  interface Listener {
    void onMasInitialized();
  }

  private static volatile boolean initialized = false;
  private static final Set<Listener> listeners = new CopyOnWriteArraySet<>();

  private Yodo1MasInitState() {}

  static boolean isInitialized() {
    return initialized;
  }

  static void markInitialized() {
    initialized = true;
    for (Listener listener : listeners) {
      listener.onMasInitialized();
    }
    listeners.clear();
  }

  static void markUninitialized() {
    initialized = false;
  }

  /** Fires immediately if the SDK is already up. */
  static void awaitInitialization(@NonNull Listener listener) {
    if (initialized) {
      listener.onMasInitialized();
      return;
    }
    listeners.add(listener);
  }

  static void cancel(@NonNull Listener listener) {
    listeners.remove(listener);
  }
}
