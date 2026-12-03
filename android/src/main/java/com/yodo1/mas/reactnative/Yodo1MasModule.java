package com.yodo1.mas.reactnative;

import android.app.Activity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.facebook.react.bridge.Arguments;
import com.facebook.react.bridge.Promise;
import com.facebook.react.bridge.ReactApplicationContext;
import com.facebook.react.bridge.ReadableMap;
import com.facebook.react.bridge.WritableMap;
import com.facebook.react.modules.core.DeviceEventManagerModule;
import com.yodo1.mas.Yodo1Mas;
import com.yodo1.mas.Yodo1MasSdkConfiguration;
import com.yodo1.mas.ad.Yodo1MasAdValue;
import com.yodo1.mas.ad.Yodo1MasFullScreenAd;
import com.yodo1.mas.appopenad.Yodo1MasAppOpenAd;
import com.yodo1.mas.appopenad.Yodo1MasAppOpenAdListener;
import com.yodo1.mas.appopenad.Yodo1MasAppOpenAdRevenueListener;
import com.yodo1.mas.error.Yodo1MasError;
import com.yodo1.mas.helper.model.Yodo1MasAdBuildConfig;
import com.yodo1.mas.interstitial.Yodo1MasInterstitialAd;
import com.yodo1.mas.interstitial.Yodo1MasInterstitialAdListener;
import com.yodo1.mas.interstitial.Yodo1MasInterstitialAdRevenueListener;
import com.yodo1.mas.reward.Yodo1MasRewardAd;
import com.yodo1.mas.reward.Yodo1MasRewardAdListener;
import com.yodo1.mas.reward.Yodo1MasRewardAdRevenueListener;

import java.util.concurrent.atomic.AtomicBoolean;

public class Yodo1MasModule extends NativeYodo1MasSpec {

  private static final String AD_TYPE_INTERSTITIAL = "interstitial";
  private static final String AD_TYPE_REWARDED = "rewarded";
  private static final String AD_TYPE_APP_OPEN = "appOpen";

  private static final String ERR_NO_ACTIVITY = "E_NO_ACTIVITY";
  private static final String ERR_NOT_INITIALIZED = "E_NOT_INITIALIZED";
  private static final String ERR_BAD_AD_TYPE = "E_BAD_AD_TYPE";
  private static final String ERR_INIT_FAILED = "E_INIT_FAILED";

  private boolean listenersAttached = false;

  public Yodo1MasModule(ReactApplicationContext context) {
    super(context);
  }

  // --- lifecycle -----------------------------------------------------------

  @Override
  public void initialize(ReadableMap options, Promise promise) {
    String appKey = options.hasKey("appKey") ? options.getString("appKey") : null;
    if (appKey == null || appKey.trim().isEmpty()) {
      promise.reject(ERR_INIT_FAILED, "`appKey` is required");
      return;
    }

    Activity activity = getReactApplicationContext().getCurrentActivity();
    if (activity == null) {
      promise.reject(
          ERR_NO_ACTIVITY,
          "No foreground Activity. Call initialize() after the app is resumed.");
      return;
    }

    Yodo1Mas mas = Yodo1Mas.getInstance();
    if (options.hasKey("gdpr")) mas.setGDPR(options.getBoolean("gdpr"));
    if (options.hasKey("ccpa")) mas.setCCPA(options.getBoolean("ccpa"));
    if (options.hasKey("coppa")) mas.setCOPPA(options.getBoolean("coppa"));
    if (options.hasKey("userIdentifier")) mas.setUserIdentifier(options.getString("userIdentifier"));

    Yodo1MasAdBuildConfig buildConfig = buildAdConfig(options);
    if (buildConfig != null) {
      mas.setAdBuildConfig(buildConfig);
    }

    attachFullScreenListeners();

    activity.runOnUiThread(
        () ->
            mas.initMas(
                activity,
                appKey,
                new Yodo1Mas.InitListener() {
                  @Override
                  public void onMasInitSuccessful() {
                    handleInitSuccess(null, promise);
                  }

                  @Override
                  public void onMasInitSuccessful(@NonNull Yodo1MasSdkConfiguration configuration) {
                    handleInitSuccess(configuration, promise);
                  }

                  @Override
                  public void onMasInitFailed(@NonNull Yodo1MasError error) {
                    Yodo1MasInitState.markUninitialized();
                    emit("initFailed", errorPayload(error));
                    promise.reject(ERR_INIT_FAILED, describe(error));
                  }
                }));
  }

  private void handleInitSuccess(
      @Nullable Yodo1MasSdkConfiguration configuration, @NonNull Promise promise) {
    WritableMap payload = Arguments.createMap();
    payload.putBoolean("initialized", true);
    if (configuration != null) {
      payload.putInt("userAge", configuration.getUserAge());
      if (configuration.getConsentFlowUserGeography() != null) {
        payload.putString(
            "consentFlowUserGeography", configuration.getConsentFlowUserGeography().name());
      }
    }

    // Release any banner views that mounted before the SDK was ready.
    Yodo1MasInitState.markInitialized();

    emit("initialized", payload.copy());
    promise.resolve(payload);
  }

  @Nullable
  private Yodo1MasAdBuildConfig buildAdConfig(@NonNull ReadableMap options) {
    boolean hasUmp = options.hasKey("ump");
    boolean hasDialog = options.hasKey("enableUserPrivacyDialog");
    boolean hasAgreement = options.hasKey("userAgreementUrl");
    boolean hasPolicy = options.hasKey("privacyPolicyUrl");
    if (!hasUmp && !hasDialog && !hasAgreement && !hasPolicy) return null;

    Yodo1MasAdBuildConfig.Builder builder = new Yodo1MasAdBuildConfig.Builder();
    if (hasUmp) {
      builder.enableUserMessageingPlatform(
          "enable".equals(options.getString("ump"))
              ? Yodo1MasAdBuildConfig.UMPState.ENABLE
              : Yodo1MasAdBuildConfig.UMPState.DISABLE);
    }
    if (hasDialog) builder.enableUserPrivacyDialog(options.getBoolean("enableUserPrivacyDialog"));
    if (hasAgreement) builder.userAgreementUrl(options.getString("userAgreementUrl"));
    if (hasPolicy) builder.privacyPolicyUrl(options.getString("privacyPolicyUrl"));
    return builder.build();
  }

  @Override
  public boolean isInitialized() {
    return Yodo1MasInitState.isInitialized();
  }

  @Override
  public String getSdkVersion() {
    return Yodo1Mas.getSdkVersion();
  }

  // --- privacy -------------------------------------------------------------

  @Override
  public void setGDPR(boolean consent) {
    Yodo1Mas.getInstance().setGDPR(consent);
  }

  @Override
  public void setCCPA(boolean doNotSell) {
    Yodo1Mas.getInstance().setCCPA(doNotSell);
  }

  @Override
  public void setCOPPA(boolean ageRestricted) {
    Yodo1Mas.getInstance().setCOPPA(ageRestricted);
  }

  @Override
  public void setUserIdentifier(String identifier) {
    Yodo1Mas.getInstance().setUserIdentifier(identifier);
  }

  @Override
  public void getPrivacySettings(Promise promise) {
    Yodo1Mas mas = Yodo1Mas.getInstance();
    WritableMap payload = Arguments.createMap();
    payload.putBoolean("gdprUserConsent", mas.isGDPRUserConsent());
    payload.putBoolean("ccpaDoNotSell", mas.isCCPADoNotSell());
    payload.putBoolean("coppaAgeRestricted", mas.isCOPPAAgeRestricted());
    payload.putString("userIdentifier", mas.getUserIdentifier());
    promise.resolve(payload);
  }

  @Override
  public void showUmpForExistingUser(Promise promise) {
    Activity activity = getReactApplicationContext().getCurrentActivity();
    if (activity == null) {
      promise.reject(ERR_NO_ACTIVITY, "No foreground Activity available to present the UMP form.");
      return;
    }

    // The listener may fire more than once on rapid re-entry; a promise can only
    // settle once, so guard it rather than letting the second call throw.
    AtomicBoolean settled = new AtomicBoolean(false);

    activity.runOnUiThread(
        () ->
            Yodo1Mas.getInstance()
                .showUmpForExistingUser(
                    activity,
                    error -> {
                      if (!settled.compareAndSet(false, true)) return;

                      WritableMap payload = Arguments.createMap();
                      // A null error means the form completed cleanly.
                      payload.putBoolean("ok", error == null);
                      if (error != null) {
                        payload.putDouble("code", error.getCode());
                        payload.putString(
                            "message",
                            error.getMessage() == null ? "Unknown error" : error.getMessage());
                      }
                      promise.resolve(payload);
                    }));
  }

  // --- full screen ads -----------------------------------------------------

  @Override
  public void loadAd(String adType, Promise promise) {
    if (!requireInitialized(promise)) return;

    Activity activity = getReactApplicationContext().getCurrentActivity();
    if (activity == null) {
      promise.reject(ERR_NO_ACTIVITY, "No foreground Activity available to load an ad.");
      return;
    }

    activity.runOnUiThread(
        () -> {
          switch (adType) {
            case AD_TYPE_INTERSTITIAL:
              Yodo1MasInterstitialAd.getInstance().loadAd(activity);
              break;
            case AD_TYPE_REWARDED:
              Yodo1MasRewardAd.getInstance().loadAd(activity);
              break;
            case AD_TYPE_APP_OPEN:
              Yodo1MasAppOpenAd.getInstance().loadAd(activity);
              break;
            default:
              promise.reject(ERR_BAD_AD_TYPE, "Unsupported adType: " + adType);
              return;
          }
          promise.resolve(null);
        });
  }

  @Override
  public void showAd(String adType, String placement, String customData, Promise promise) {
    if (!requireInitialized(promise)) return;

    Activity activity = getReactApplicationContext().getCurrentActivity();
    if (activity == null) {
      promise.reject(ERR_NO_ACTIVITY, "No foreground Activity available to show an ad.");
      return;
    }

    Yodo1MasFullScreenAd<?> ad;
    switch (adType) {
      case AD_TYPE_INTERSTITIAL:
        ad = Yodo1MasInterstitialAd.getInstance();
        break;
      case AD_TYPE_REWARDED:
        ad = Yodo1MasRewardAd.getInstance();
        break;
      case AD_TYPE_APP_OPEN:
        ad = Yodo1MasAppOpenAd.getInstance();
        break;
      default:
        promise.reject(ERR_BAD_AD_TYPE, "Unsupported adType: " + adType);
        return;
    }

    // JS sends "" for "not set"; the SDK's own overloads use null for that,
    // and every shorter showAd variant forwards to this one.
    String placementOrNull =
        placement == null || placement.trim().isEmpty() ? null : placement;
    // Custom data exists to fill {CUSTOM_DATA} in S2S rewarded callbacks, so it
    // is only forwarded for rewarded ads. The JS layer already rejects it for
    // the other types; this is the backstop.
    String customDataOrNull =
        AD_TYPE_REWARDED.equals(adType) && customData != null && !customData.isEmpty()
            ? customData
            : null;

    activity.runOnUiThread(
        () -> {
          ad.showAd(activity, placementOrNull, customDataOrNull);
          promise.resolve(null);
        });
  }

  @Override
  public void isAdLoaded(String adType, Promise promise) {
    switch (adType) {
      case AD_TYPE_INTERSTITIAL:
        promise.resolve(Yodo1MasInterstitialAd.getInstance().isLoaded());
        return;
      case AD_TYPE_REWARDED:
        promise.resolve(Yodo1MasRewardAd.getInstance().isLoaded());
        return;
      case AD_TYPE_APP_OPEN:
        promise.resolve(Yodo1MasAppOpenAd.getInstance().isLoaded());
        return;
      default:
        promise.reject(ERR_BAD_AD_TYPE, "Unsupported adType: " + adType);
    }
  }

  @Override
  public void setAutoDelayIfLoadFail(String adType, boolean enabled) {
    switch (adType) {
      case AD_TYPE_INTERSTITIAL:
        Yodo1MasInterstitialAd.getInstance().autoDelayIfLoadFail = enabled;
        break;
      case AD_TYPE_REWARDED:
        Yodo1MasRewardAd.getInstance().autoDelayIfLoadFail = enabled;
        break;
      case AD_TYPE_APP_OPEN:
        Yodo1MasAppOpenAd.getInstance().autoDelayIfLoadFail = enabled;
        break;
      default:
        // Unknown formats are ignored: this is a fire-and-forget setter.
        break;
    }
  }

  // --- banners -------------------------------------------------------------

  @Override
  public void getBannerSize(String size, double containerWidth, Promise promise) {
    double[] resolved =
        Yodo1MasBannerSizes.expectedSizeDp(getReactApplicationContext(), size, containerWidth);
    WritableMap payload = Arguments.createMap();
    payload.putDouble("width", resolved[0]);
    payload.putDouble("height", resolved[1]);
    promise.resolve(payload);
  }

  // --- tooling -------------------------------------------------------------

  @Override
  public void showDebugger() {
    Activity activity = getReactApplicationContext().getCurrentActivity();
    if (activity != null) {
      activity.runOnUiThread(() -> Yodo1Mas.getInstance().showDebugger(activity));
    }
  }

  @Override
  public void showPopupToReportAd() {
    Activity activity = getReactApplicationContext().getCurrentActivity();
    if (activity != null) {
      activity.runOnUiThread(() -> Yodo1Mas.getInstance().showPopupToReportAd(activity));
    }
  }

  // --- events --------------------------------------------------------------

  @Override
  public void addListener(String eventName) {
    // Required by NativeEventEmitter; subscriptions are tracked on the JS side.
  }

  @Override
  public void removeListeners(double count) {
    // Required by NativeEventEmitter.
  }

  private void emit(@NonNull String eventName, @Nullable WritableMap payload) {
    ReactApplicationContext context = getReactApplicationContext();
    if (!context.hasActiveReactInstance()) return;
    context
        .getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter.class)
        .emit(eventName, payload);
  }

  private WritableMap adPayload(@NonNull String adType) {
    WritableMap payload = Arguments.createMap();
    payload.putString("adType", adType);
    return payload;
  }

  private WritableMap adErrorPayload(@NonNull String adType, @Nullable Yodo1MasError error) {
    WritableMap payload = adPayload(adType);
    payload.putDouble("code", error == null ? 0 : error.getCode());
    payload.putString("message", error == null ? "Unknown error" : error.getMessage());
    return payload;
  }

  private WritableMap revenuePayload(@NonNull String adType, @Nullable Yodo1MasAdValue value) {
    WritableMap payload = adPayload(adType);
    payload.putDouble("revenue", value == null ? 0 : value.getRevenue());
    payload.putString("currency", value == null || value.getCurrency() == null ? "" : value.getCurrency());
    payload.putString(
        "precision",
        value == null || value.getRevenuePrecision() == null ? "" : value.getRevenuePrecision());
    payload.putString(
        "network", value == null || value.getNetworkName() == null ? "" : value.getNetworkName());
    return payload;
  }

  private static WritableMap errorPayload(@Nullable Yodo1MasError error) {
    WritableMap payload = Arguments.createMap();
    payload.putDouble("code", error == null ? 0 : error.getCode());
    payload.putString("message", error == null ? "Unknown error" : error.getMessage());
    return payload;
  }

  private static String describe(@Nullable Yodo1MasError error) {
    if (error == null) return "Unknown error";
    return error.getMessage() + " (code " + error.getCode() + ")";
  }

  private boolean requireInitialized(@NonNull Promise promise) {
    if (Yodo1MasInitState.isInitialized()) return true;
    promise.reject(
        ERR_NOT_INITIALIZED, "MAS is not initialized. Await Yodo1Mas.initialize() first.");
    return false;
  }

  private void attachFullScreenListeners() {
    if (listenersAttached) return;
    listenersAttached = true;

    Yodo1MasInterstitialAd interstitial = Yodo1MasInterstitialAd.getInstance();
    interstitial.setAdListener(
        new Yodo1MasInterstitialAdListener() {
          @Override
          public void onInterstitialAdLoaded(Yodo1MasInterstitialAd ad) {
            emit("adLoaded", adPayload(AD_TYPE_INTERSTITIAL));
          }

          @Override
          public void onInterstitialAdFailedToLoad(
              Yodo1MasInterstitialAd ad, @NonNull Yodo1MasError error) {
            emit("adFailedToLoad", adErrorPayload(AD_TYPE_INTERSTITIAL, error));
          }

          @Override
          public void onInterstitialAdOpened(Yodo1MasInterstitialAd ad) {
            emit("adOpened", adPayload(AD_TYPE_INTERSTITIAL));
          }

          @Override
          public void onInterstitialAdFailedToOpen(
              Yodo1MasInterstitialAd ad, @NonNull Yodo1MasError error) {
            emit("adFailedToOpen", adErrorPayload(AD_TYPE_INTERSTITIAL, error));
          }

          @Override
          public void onInterstitialAdClosed(Yodo1MasInterstitialAd ad) {
            emit("adClosed", adPayload(AD_TYPE_INTERSTITIAL));
          }
        });
    interstitial.setAdRevenueListener(
        new Yodo1MasInterstitialAdRevenueListener() {
          @Override
          public void onInterstitialAdPayRevenue(
              Yodo1MasInterstitialAd ad, @Nullable Yodo1MasAdValue value) {
            emit("adRevenuePaid", revenuePayload(AD_TYPE_INTERSTITIAL, value));
          }
        });

    Yodo1MasRewardAd reward = Yodo1MasRewardAd.getInstance();
    reward.setAdListener(
        new Yodo1MasRewardAdListener() {
          @Override
          public void onRewardAdLoaded(Yodo1MasRewardAd ad) {
            emit("adLoaded", adPayload(AD_TYPE_REWARDED));
          }

          @Override
          public void onRewardAdFailedToLoad(Yodo1MasRewardAd ad, @NonNull Yodo1MasError error) {
            emit("adFailedToLoad", adErrorPayload(AD_TYPE_REWARDED, error));
          }

          @Override
          public void onRewardAdOpened(Yodo1MasRewardAd ad) {
            emit("adOpened", adPayload(AD_TYPE_REWARDED));
          }

          @Override
          public void onRewardAdFailedToOpen(Yodo1MasRewardAd ad, @NonNull Yodo1MasError error) {
            emit("adFailedToOpen", adErrorPayload(AD_TYPE_REWARDED, error));
          }

          @Override
          public void onRewardAdClosed(Yodo1MasRewardAd ad) {
            emit("adClosed", adPayload(AD_TYPE_REWARDED));
          }

          @Override
          public void onRewardAdEarned(Yodo1MasRewardAd ad) {
            emit("adRewardEarned", adPayload(AD_TYPE_REWARDED));
          }
        });
    reward.setAdRevenueListener(
        new Yodo1MasRewardAdRevenueListener() {
          @Override
          public void onRewardAdPayRevenue(Yodo1MasRewardAd ad, @Nullable Yodo1MasAdValue value) {
            emit("adRevenuePaid", revenuePayload(AD_TYPE_REWARDED, value));
          }
        });

    Yodo1MasAppOpenAd appOpen = Yodo1MasAppOpenAd.getInstance();
    appOpen.setAdListener(
        new Yodo1MasAppOpenAdListener() {
          @Override
          public void onAppOpenAdLoaded(Yodo1MasAppOpenAd ad) {
            emit("adLoaded", adPayload(AD_TYPE_APP_OPEN));
          }

          @Override
          public void onAppOpenAdFailedToLoad(Yodo1MasAppOpenAd ad, @NonNull Yodo1MasError error) {
            emit("adFailedToLoad", adErrorPayload(AD_TYPE_APP_OPEN, error));
          }

          @Override
          public void onAppOpenAdOpened(Yodo1MasAppOpenAd ad) {
            emit("adOpened", adPayload(AD_TYPE_APP_OPEN));
          }

          @Override
          public void onAppOpenAdFailedToOpen(Yodo1MasAppOpenAd ad, @NonNull Yodo1MasError error) {
            emit("adFailedToOpen", adErrorPayload(AD_TYPE_APP_OPEN, error));
          }

          @Override
          public void onAppOpenAdClosed(Yodo1MasAppOpenAd ad) {
            emit("adClosed", adPayload(AD_TYPE_APP_OPEN));
          }
        });
    appOpen.setAdRevenueListener(
        new Yodo1MasAppOpenAdRevenueListener() {
          @Override
          public void onAppOpenAdPayRevenue(Yodo1MasAppOpenAd ad, @Nullable Yodo1MasAdValue value) {
            emit("adRevenuePaid", revenuePayload(AD_TYPE_APP_OPEN, value));
          }
        });
  }
}
