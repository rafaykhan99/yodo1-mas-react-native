# Changelog

## Unreleased

**Ads**

- `showAd('rewarded', placement?, customData?)` takes an optional custom data
  string, up to 8 KB, which fills the `{CUSTOM_DATA}` macro in MAS's
  server-to-server rewarded callbacks. Only rewarded ads accept it, because MAS
  sends no callback for the other formats. Passing it with `'interstitial'` or
  `'appOpen'` is a TypeScript error and rejects at runtime. Existing
  two-argument calls behave exactly as before.

**Docs**

- New README section on server-to-server rewarded callbacks, showing which
  plugin call fills `{USER_ID}`, `{PLACEMENT}` and `{CUSTOM_DATA}`.

## 0.2.0

**Ads**

- Native ads as a real React Native view (`<Yodo1MasNativeAd />`). The mediated
  network fits its template to the box the component is laid out in. Supports
  `placement`, `customData`, `adBackgroundColor`, `autoLoad`, imperative
  `loadAd`/`destroyAd` through a ref, and load, failure and revenue events.
  `onAdClicked` fires on both platforms with MAS 4.18.2 or later.
- Default MAS SDK bumped to 4.18.2 on Android and iOS.

**Breaking (Android)**

- MAS 4.18.2's mediation adapters depend on Kotlin stdlib 2.3, so apps now need
  Kotlin 2.2 or later. React Native 0.81 defaults to 2.1.20. Raise
  `kotlinVersion` and pin `kotlin-gradle-plugin:$kotlinVersion` in
  `android/build.gradle`, or stay on MAS 4.18.1 with
  `Yodo1Mas_sdkVersion = "4.18.1"`.

## 0.1.0

First release. Wraps Yodo1 MAS 4.18.1 on Android and iOS behind a New
Architecture TurboModule and a Fabric view component.

**Ads**

- Interstitial, rewarded and app-open: `loadAd`, `showAd`, `isAdLoaded`,
  `setAutoDelayIfLoadFail`, with placement support.
- Banners as a real React Native view (`<Yodo1MasBanner />`) rather than a
  fixed-position overlay — five sizes, `autoLoad`, `hideUntilLoaded`, imperative
  `loadAd`/`destroyAd` via ref, and self-reported sizing so layout does not jump
  when a creative arrives.
- Revenue reporting on every format, with network attribution.

**Privacy**

- GDPR, CCPA and COPPA at init or at runtime; `getPrivacySettings` to read back.
- Google UMP consent flow, the built-in MAS privacy dialog, and iOS App
  Tracking Transparency, all configurable from JS.
- `showUmpForExistingUser` so EEA users can revisit their consent choice, which
  Google requires and the init-time flow does not provide.

**Tooling**

- Mediation debugger and "report this ad" sheet.
- `example/` app exercising every format, with a live event log.

Known gaps: full-screen formats have been verified to build and register but
not driven on a physical device; the privacy dialog's colours, the personalized
ads toggle and the IAB TCF consent string are not yet surfaced.
