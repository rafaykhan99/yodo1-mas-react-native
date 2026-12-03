# Integration guide

Start to finish, for a React Native app on the New Architecture. Every step
here was exercised against a real MAS account — the troubleshooting section at
the end lists the errors actually hit while doing so, not hypothetical ones.

**Requirements**

| | |
| --- | --- |
| React Native | ≥ 0.76, New Architecture enabled |
| Android | `minSdk` 24, `compileSdk` 35+, JDK 17, Kotlin 2.2+ (see 2.3) |
| iOS | 15.1+, CocoaPods, Xcode 16+ |
| MAS | 4.18.2 (Android artifact + iOS pod) |

Before you write any code, get these from the Yodo1 dashboard: a **MAS app key
per platform** (they differ — one for the iOS listing, one for Android) and the
**AdMob application ID** attached to each app profile.

---

## 1. Install

```sh
npm install https://github.com/rafaykhan99/yodo1-mas-react-native/releases/download/v0.2.1/react-native-yodo1-0.2.1.tgz
```

Autolinking finds the module on both platforms. Nothing to register manually.

---

## 2. Android

### 2.1 Ad network repositories

Gradle resolves your app's dependency graph using **your app's** repositories,
not the ones declared inside a library module. Without this the mediation
adapters fail to resolve. Add to the bottom of `android/build.gradle`:

```groovy
apply from: file("../node_modules/react-native-yodo1/android/yodo1-repositories.gradle")
```

### 2.2 Manifest

Two changes in `android/app/src/main/AndroidManifest.xml`:

```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">

  <application
      ...
      tools:replace="android:allowBackup">

    <meta-data
        android:name="com.google.android.gms.ads.APPLICATION_ID"
        android:value="ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY" />
  </application>
</manifest>
```

`tools:replace` is required because MAS's AdMob adapter declares
`allowBackup="true"` while the React Native template declares `"false"`, and the
manifest merger treats that as a conflict.

The AdMob meta-data is not optional — the Google Mobile Ads SDK throws at
startup without it. It must match the AdMob ID on your MAS app profile, or MAS
fails init with `APP_ID_UNVERIFIED` (`-400001`).

### 2.3 Choosing a MAS edition

The plugin pulls `com.yodo1.mas:full`, which bundles every mediation adapter.
To pin or slim it, in `android/build.gradle`:

```groovy
buildscript {
  ext {
    Yodo1Mas_sdkArtifact = "com.yodo1.mas:core"   // core has no adapters
    Yodo1Mas_sdkVersion  = "4.18.2"
  }
}
```

MAS 4.18.2's mediation adapters need **Kotlin 2.2 or later**. React Native
0.81 defaults to 2.1.20, so raise it, and pin the Kotlin Gradle plugin to that
version. React Native's Gradle plugin otherwise keeps pulling in 2.1.20:

```groovy
buildscript {
  ext {
    kotlinVersion = "2.2.20"
  }
  dependencies {
    classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:$kotlinVersion")
  }
}
```

---

## 3. iOS

### 3.1 Podfile

The MAS pods are not on the public CocoaPods trunk. Add Yodo1's spec repo at
the **top** of `ios/Podfile`, above everything else:

```ruby
source 'https://github.com/Yodo1Games/MAS-Spec.git'
source 'https://cdn.cocoapods.org/'

# MAS ships static xcframeworks.
use_frameworks! :linkage => :static
```

Then:

```sh
cd ios && pod install
```

Expect this to take a while and pull >1 GB the first time — the full mediation
set is large.

To use a lighter edition:

```sh
YODO1_MAS_POD=Yodo1MasLite YODO1_MAS_VERSION=4.18.2 pod install
```

### 3.2 Info.plist

```xml
<key>GADApplicationIdentifier</key>
<string>ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY</string>
<key>GADIsAdManagerApp</key>
<true/>
<key>NSUserTrackingUsageDescription</key>
<string>This identifier will be used to deliver personalized ads to you.</string>
```

Also add the `SKAdNetworkItems` list from the
[MAS iOS integration guide](https://developers.yodo1.com/docs/sdk/guides/ios/integration).
`NSUserTrackingUsageDescription` is only needed if you let MAS present the ATT
prompt.

### 3.3 Always open the `.xcworkspace`

CocoaPods integration lives in the workspace. Opening `.xcodeproj` builds
without the pods and fails.

---

## 4. Initialize

Initialize once, early, and wait for it before showing ads. Banners are the
exception — they queue themselves and load as soon as the SDK is ready, so you
can mount them before init resolves.

```tsx
import { AppState, Platform } from 'react-native';
import Yodo1Mas from 'react-native-yodo1';

const APP_KEY = Platform.select({
  ios: 'YOUR_IOS_MAS_APP_KEY',
  android: 'YOUR_ANDROID_MAS_APP_KEY',
  default: '',
});

useEffect(() => {
  let started = false;
  const start = () => {
    if (started) return;
    started = true;

    Yodo1Mas.initialize({
      appKey: APP_KEY,
      gdpr: true,
      ccpa: false,
      coppa: false,
      ump: 'enable',
      enableATTAuthorization: true, // iOS
    }).catch((error) => console.warn('MAS init failed', error));
  };

  // iOS: MAS presents the ATT prompt from inside init, and iOS silently drops
  // that request unless the app is already active — the prompt would then not
  // appear until the next launch, with init stalled until it is answered.
  if (AppState.currentState === 'active') {
    start();
    return;
  }
  const sub = AppState.addEventListener('change', (s) => {
    if (s === 'active') {
      sub.remove();
      start();
    }
  });
  return () => sub.remove();
}, []);
```

Set privacy flags **before** init (as above, or via `setGDPR`/`setCCPA`/
`setCOPPA`) so the consent state reaches the networks at startup.

If you use UMP or any CMP, let it determine consent rather than hardcoding
`gdpr: true` — that flag asserts the user *has* consented.

---

## 5. Your first ad

### Banner

```tsx
import { Yodo1MasBanner } from 'react-native-yodo1';

<Yodo1MasBanner size="adaptiveBanner" placement="home_footer" />
```

It is an ordinary view — put it in a flex layout, a `ScrollView`, an
`Animated.View`, wherever it belongs. It reserves its slot before the network
responds so nothing jumps.

### Native

```tsx
import { Yodo1MasNativeAd } from 'react-native-yodo1';

<Yodo1MasNativeAd placement="feed_native" style={{ height: 300 }} />
```

The network fits its template to the box you give it, so give it a height.
The default is 300. See the [README](../README.md#native-ads) for props and
sizing.

### Full screen

```tsx
await Yodo1Mas.loadAd('rewarded');

if (await Yodo1Mas.isAdLoaded('rewarded')) {
  await Yodo1Mas.showAd('rewarded', 'level_complete');
}

const sub = Yodo1Mas.addListener('adRewardEarned', () => grantReward());
```

`showAd` resolves once the request is handed to MAS. Use the events for the
real outcome.

If you grant rewards from your server through MAS's server-to-server callbacks,
pass `userIdentifier` to `initialize` and a custom data string as the third
argument of `showAd('rewarded', …)`. Custom data is accepted for rewarded ads
only. The README section
[Server-to-server rewarded callbacks](../README.md#server-to-server-rewarded-callbacks)
shows which value fills which macro.

---

## 6. Verify it works

Watch the events — they carry the real MAS error codes:

```tsx
Yodo1Mas.addListener('adFailedToLoad', (e) =>
  console.log(e.adType, e.message, e.code)
);
```

`Yodo1Mas.showDebugger()` opens the MAS mediation debugger, which shows which
adapters initialized and which are misconfigured.

---

## Troubleshooting

| Symptom | Cause and fix |
| --- | --- |
| `TurboModuleRegistry.getEnforcing(...): 'Yodo1Mas' could not be found` | New Architecture is off, or iOS pods are stale. Run `pod install` and open the `.xcworkspace`. |
| Init fails with `-400001` `APP_ID_UNVERIFIED` | The AdMob app ID in your manifest/Info.plist does not match the one on your MAS app profile — or the bundle ID / app key pair is wrong. Note the app key differs per platform. |
| Banner fails with `-600204` "does not support multiple banners" | Your MAS app profile permits one banner at a time and you have two mounted. Show one, or ask Yodo1 support to enable multiple. |
| UMP returns `-700001` `notEuGeography` | Working as intended — the user is outside the EEA, so there is no consent form. Hide your privacy-settings entry for them. |
| ATT prompt appears on the *second* launch | `initialize()` ran before the app was `active`; iOS drops the request silently. Use the `AppState` gate in step 4. |
| Android: `Could not find com.anythink.sdk:...` | Your DNS blackholes `android-sdk.is.com` (ironSource's Maven) as an ad domain. Check with `nslookup android-sdk.is.com` — if it returns `127.0.0.1`, switch resolver or exclude the ironSource/TopOn adapters. |
| Android: `Manifest merger failed ... allowBackup` | Missing `tools:replace="android:allowBackup"`, step 2.2. |
| Android: mediation artifacts fail to resolve | Missing the repositories script, step 2.1. |
| Android: `Module was compiled with an incompatible version of Kotlin ... 2.3.0, expected version is 2.1.0` | MAS 4.18.2's adapters need Kotlin 2.2+. Raise `kotlinVersion` and pin `kotlin-gradle-plugin:$kotlinVersion`, step 2.3. |
| iOS: `call to consteval function ... is not a constant expression` in `fmt` | React Native 0.81 pins fmt 11.0.2, which Xcode 26's clang rejects; unrelated to this plugin. Patch it from your Podfile `post_install` — see [`example/ios/Podfile`](../example/ios/Podfile). |

---

## Reference

Full API — every method, prop, event and type — is in the
[README](../README.md). A working app exercising all of it is in
[`example/`](../example).
