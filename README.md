# react-native-yodo1

React Native bindings for the [Yodo1 MAS](https://developers.yodo1.com/docs/sdk/guides/android/integration)
ad mediation SDK.

Covers banners, native ads, interstitials, rewarded and app-open ads.

The banner is a **real React Native view**, not a fixed overlay. It lays out with
flexbox, scrolls inside a `ScrollView`, can be animated, and reports its own
size back to JS — so you place it wherever it belongs in your tree instead of
choosing between "top" and "bottom".

> **Platform support:** Android (MAS 4.18.2) and iOS (MAS 4.18.2). Requires
> React Native ≥ 0.76 with the New Architecture enabled.

**[Full integration guide →](docs/INTEGRATION.md)** — step by step, both platforms,
plus a troubleshooting table for the errors you are most likely to hit first.

## Install

Not on the npm registry yet. Install the release tarball, which ships prebuilt
so there is no build step on your machine:

```sh
npm install https://github.com/rafaykhan99/yodo1-mas-react-native/releases/download/v0.2.1/react-native-yodo1-0.2.1.tgz
```

Or pin it in `package.json`:

```json
"dependencies": {
  "react-native-yodo1": "https://github.com/rafaykhan99/yodo1-mas-react-native/releases/download/v0.2.1/react-native-yodo1-0.2.1.tgz"
}
```

Autolinking works exactly as it would from npm. Once the package is on the
registry this becomes `npm install react-native-yodo1`.

### Android

Autolinking picks the module up. Then edit
`android/app/src/main/AndroidManifest.xml`. Two changes are needed:

```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">
  <!-- MAS's AdMob adapter sets allowBackup="true"; the React Native template
       sets "false". Without tools:replace the manifest merger fails. -->
  <application ... tools:replace="android:allowBackup">

    <!-- MAS mediates through the Google Mobile Ads SDK, which throws at
         startup if this is absent. It must match the AdMob app ID on your MAS
         app profile, or MAS init fails with APP_ID_UNVERIFIED. -->
    <meta-data
        android:name="com.google.android.gms.ads.APPLICATION_ID"
        android:value="ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY" />
  </application>
</manifest>
```

**You must add the ad network Maven repositories to your app.** Gradle resolves
your app's dependency graph using *your app's* repositories, not those declared
inside a library module, so the mediation adapters will not resolve otherwise.
Add this to the bottom of `android/build.gradle`:

```groovy
apply from: file("../node_modules/react-native-yodo1/android/yodo1-repositories.gradle")
```

The plugin depends on `com.yodo1.mas:full`, which bundles every mediation
adapter. To slim the build down or pin a version, override the properties in
`android/build.gradle`:

```groovy
buildscript {
  ext {
    Yodo1Mas_sdkArtifact = "com.yodo1.mas:core"
    Yodo1Mas_sdkVersion  = "4.18.2"
  }
}
```

#### Kotlin 2.2 or later

MAS 4.18.2's mediation adapters depend on Kotlin stdlib 2.3. A Kotlin compiler
older than 2.2 can't read that, and React Native 0.81 apps default to 2.1.20,
so the build fails in `compileDebugKotlin` with *"Module was compiled with an
incompatible version of Kotlin"*. Raise `kotlinVersion` and pin the Kotlin
Gradle plugin to it in `android/build.gradle`. Setting `kotlinVersion` alone
isn't enough, because React Native's Gradle plugin still pulls in 2.1.20.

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

#### If ironSource fails to resolve

Some ISP and corporate DNS resolvers blackhole `android-sdk.is.com` — ironSource's
Maven host — as an ad domain, returning `127.0.0.1`. Check with
`nslookup android-sdk.is.com`. Either switch resolver, or drop the ironSource and
TopOn adapters; see the `configurations.configureEach` block in
[`example/android/app/build.gradle`](example/android/app/build.gradle).

### iOS

The MAS pods are not on the public CocoaPods trunk, so add Yodo1's spec repo to
the **top** of `ios/Podfile`:

```ruby
source 'https://github.com/Yodo1Games/MAS-Spec.git'
source 'https://cdn.cocoapods.org/'

# MAS ships static xcframeworks.
use_frameworks! :linkage => :static
```

Then `cd ios && pod install`.

To use a lighter MAS edition, set the environment variables the podspec reads:

```sh
YODO1_MAS_POD=Yodo1MasLite YODO1_MAS_VERSION=4.18.2 pod install
```

Add to `ios/<App>/Info.plist`:

```xml
<key>GADApplicationIdentifier</key>
<string>ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY</string>
<key>GADIsAdManagerApp</key>
<true/>
<key>NSUserTrackingUsageDescription</key>
<string>This identifier will be used to deliver personalized ads to you.</string>
```

You also need the `SKAdNetworkItems` list from the
[MAS iOS integration guide](https://developers.yodo1.com/docs/sdk/guides/ios/integration).
`NSUserTrackingUsageDescription` is only required if you let MAS present the ATT
prompt (see `enableATTAuthorization` below).

#### Known toolchain issue: fmt + Xcode 26

React Native 0.81 pins `fmt` 11.0.2, whose `consteval` format-string
constructor Xcode 26's clang rejects:

```
fmt/format-inl.h:59:24: error: call to consteval function
  'fmt::basic_format_string<...>' is not a constant expression
```

This is unrelated to this plugin — it breaks any RN 0.81 app on Xcode 26.
Upstream fixed it in fmt 11.1. Until RN ships a newer fmt, patch it from your
Podfile's `post_install`; see
[`example/ios/Podfile`](example/ios/Podfile) for the hook.

## Example app

`example/` is a working RN app wired to this plugin: buttons to load/show every
full-screen format, a size switcher for all five banner formats, an anchored
adaptive banner that is an ordinary flex sibling, an inline banner that scrolls
with the content, a native ad with a slot-height switcher, and a live event log.

```sh
cd example && npm install

# iOS
cd ios && USE_FRAMEWORKS=static pod install && cd ..
npm start            # in one shell
npm run ios          # in another

# Android — release APK
cd android
./gradlew assembleRelease \
  -PyodoApplicationId=com.your.app \
  -PyodoAdmobAppId=ca-app-pub-XXXX~YYYY
# -> app/build/outputs/apk/release/app-release.apk
```

Set `APP_KEY` in `example/App.tsx` and `GADApplicationIdentifier` in
`example/ios/Example/Info.plist` to your own values first. On Android, the
package name and the AdMob ID are build flags (`-PyodoApplicationId=`,
`-PyodoAdmobAppId=`), so neither has to be written into a tracked file. MAS
checks the app key against the package name, so the two must belong to the same
app profile.

## Initialize

Initialization needs a foreground activity, so call it from your app once
mounted. Ads requested before this resolves are queued, not lost.

```tsx
import Yodo1Mas from 'react-native-yodo1';

await Yodo1Mas.initialize({
  appKey: 'YOUR_MAS_APP_KEY',
  gdpr: true,
  ccpa: false,
  coppa: false,
  ump: 'enable',
  // iOS only — lets MAS present the ATT prompt during init.
  enableATTAuthorization: true,
});
```

On iOS the result also carries `attTrackingStatus`
(`authorized` | `denied` | `restricted` | `notDetermined` | `unavailable`).

### Initialize once the app is active (iOS)

If you set `enableATTAuthorization`, MAS presents the App Tracking Transparency
prompt from inside init — and **iOS silently drops that request unless the app
is already `active`**. No error, no log. The status stays `notDetermined`, so
the prompt does not appear until the *next* launch, and MAS blocks
initialization until it is answered. Wait for `active` before initializing:

```tsx
import { AppState } from 'react-native';

useEffect(() => {
  let started = false;
  const start = () => {
    if (started) return;
    started = true;
    Yodo1Mas.initialize({ appKey: '…', enableATTAuthorization: true });
  };

  if (AppState.currentState === 'active') {
    start();
    return;
  }
  const sub = AppState.addEventListener('change', (state) => {
    if (state === 'active') {
      sub.remove();
      start();
    }
  });
  return () => sub.remove();
}, []);
```

This is deliberately left to the app rather than done inside the plugin — only
you know when your game is ready to interrupt the player with a consent prompt.
[`example/App.tsx`](example/App.tsx) implements it.

## Banners

```tsx
import { Yodo1MasBanner } from 'react-native-yodo1';

<Yodo1MasBanner size="adaptiveBanner" placement="home_footer" />;
```

That is the whole integration. The component asks for an ad as soon as the SDK
is ready, reserves the right amount of space up front so nothing jumps when the
creative arrives, and tears the ad view down when unmounted.

### Why it isn't a fixed-position overlay

MAS exposes its banner as a plain `FrameLayout` on Android and a plain `UIView`
on iOS (both called `Yodo1MasBannerAdView`), so this plugin hosts it inside a
normal RN view manager / Fabric component view. MAS itself deprecated its
fixed-align API (`showBannerAdWithAlign:`) in favour of that view. Everything
you would expect of a view works:

```tsx
// Pinned above a tab bar, respecting safe area
<View style={{ paddingBottom: insets.bottom }}>
  <Yodo1MasBanner size="adaptiveBanner" />
  <TabBar />
</View>

// Inline in a feed, between rows
<FlatList
  data={items}
  renderItem={({ item, index }) => (
    <>
      <Row item={item} />
      {index % 10 === 9 && <Yodo1MasBanner size="mediumRectangle" />}
    </>
  )}
/>

// Animated in and out
<Animated.View style={{ opacity, transform: [{ translateY }] }}>
  <Yodo1MasBanner size="banner" />
</Animated.View>
```

### Sizing

| `size`             | Footprint                                          |
| ------------------ | -------------------------------------------------- |
| `banner`           | 320 × 50                                           |
| `largeBanner`      | 320 × 100                                          |
| `mediumRectangle`  | 300 × 250 (IAB MREC)                               |
| `smartBanner`      | full width, 32/50/90 by screen size                |
| `adaptiveBanner`   | full width of its container, height set by network |

The view publishes its footprint on mount and again once an ad is filled;
`onSizeChange` surfaces both. On Android the second report is the real measured
size of the creative; on iOS it comes from MAS's own
`+[Yodo1MasBanner sizeFromAdSize:]`. Either way the layout settles before the
network responds, so nothing jumps. You can override the box entirely with
`style` — the ad is centred inside whatever you give it.

If you would rather compute layout yourself:

```tsx
const { width, height } = await Yodo1Mas.getBannerSize('adaptiveBanner', containerWidth);
```

### Props

| Prop              | Type                          | Default    | Notes                                             |
| ----------------- | ----------------------------- | ---------- | ------------------------------------------------- |
| `size`            | `BannerAdSize`                | `'banner'` | See table above.                                   |
| `placement`       | `string`                      | —          | Placement name from the Yodo1 dashboard.           |
| `customData`      | `string`                      | —          | Forwarded to the mediated networks.                |
| `autoLoad`        | `boolean`                     | `true`     | Set `false` to load through the ref.               |
| `hideUntilLoaded` | `boolean`                     | `false`    | Collapse to zero height until an ad is on screen.  |
| `style`           | `StyleProp<ViewStyle>`        | —          | Applied on top of the computed size.               |

Events: `onAdLoaded`, `onAdFailedToLoad`, `onAdOpened`, `onAdFailedToOpen`,
`onAdClosed`, `onAdRevenuePaid`, `onSizeChange`. Each receives the payload
directly, not a synthetic event.

### Manual control

```tsx
const banner = useRef<Yodo1MasBannerHandle>(null);

<Yodo1MasBanner ref={banner} autoLoad={false} size="banner" />;

banner.current?.loadAd();    // request (or refresh) an ad
banner.current?.destroyAd(); // release the ad view
```

Changing `size`, `placement`, or `customData` rebuilds the ad view and reloads
automatically — MAS requires those to be set before `loadAd()`.

## Native ads

```tsx
import { Yodo1MasNativeAd } from 'react-native-yodo1';

<Yodo1MasNativeAd placement="feed_native" style={{ height: 300 }} />;
```

MAS native ads are **templates**. The mediated network draws the headline, icon,
media and call-to-action inside the box you give it. You size the slot with
`style` like any other view, and the template fits itself to that box. The Yodo1
dashboard decides whether the small or medium template is used. Width defaults
to the parent's width and height to `300`.

The slot's size is read **when the ad is requested**, so the component waits
for its first layout before loading. If you resize the slot later, call
`loadAd()` through the ref to have the network lay the template out again.

```tsx
<FlatList
  data={posts}
  renderItem={({ item, index }) => (
    <>
      <Post {...item} />
      {index % 8 === 7 && (
        <Yodo1MasNativeAd placement="feed_native" style={{ height: 120 }} />
      )}
    </>
  )}
/>
```

| Prop                | Type                   | Default | Notes                                       |
| ------------------- | ---------------------- | ------- | ------------------------------------------- |
| `placement`         | `string`               | —       | Placement name from the Yodo1 dashboard.    |
| `customData`        | `string`               | —       | Forwarded to the mediated networks. Max 8KB. |
| `adBackgroundColor` | `ColorValue`           | —       | Painted behind the template.                |
| `autoLoad`          | `boolean`              | `true`  | Set `false` to load through the ref.        |
| `style`             | `StyleProp<ViewStyle>` | —       | The box the template is fitted to.          |

Events: `onAdLoaded` (with the slot `width`/`height`), `onAdFailedToLoad`,
`onAdClicked`, `onAdRevenuePaid`. `onAdClicked` needs MAS 4.18.2 or later. Earlier
SDKs have no click callback for native ads.

A `Yodo1MasNativeAdHandle` ref exposes `loadAd()`, which replaces the current
ad with a fresh one, and `destroyAd()`. Changing `placement` or `customData`
requests a new ad automatically. Changing `adBackgroundColor` repaints the
current ad without a reload.

## Full-screen ads

```tsx
import Yodo1Mas from 'react-native-yodo1';

await Yodo1Mas.loadAd('rewarded');

if (await Yodo1Mas.isAdLoaded('rewarded')) {
  await Yodo1Mas.showAd('rewarded', 'level_complete');
}
```

`adType` is `'interstitial' | 'rewarded' | 'appOpen'`. `showAd` resolves once
the show request is handed to MAS; use the events for the actual outcome.

`showAd` takes an optional `placement`, the placement name from the Yodo1
dashboard. Rewarded ads also take an optional `customData` string, which
fills `{CUSTOM_DATA}` in
[server-to-server rewarded callbacks](#server-to-server-rewarded-callbacks):

```tsx
await Yodo1Mas.showAd('interstitial', 'level_end');
await Yodo1Mas.showAd('rewarded', 'level_complete', JSON.stringify({ level: 12 }));
```

Custom data is rewarded-only because MAS sends no callback for interstitial or
app-open ads, so it would have no effect there. Passing it with
`'interstitial'` or `'appOpen'` is a TypeScript error, and at runtime `showAd`
rejects.

```tsx
const sub = Yodo1Mas.addListener('adRewardEarned', ({ adType }) => {
  grantReward();
});

// later
sub.remove();
```

Events: `initialized`, `initFailed`, `adLoaded`, `adFailedToLoad`, `adOpened`,
`adFailedToOpen`, `adClosed`, `adRewardEarned`, `adRevenuePaid`. Every ad event
carries the `adType` it belongs to.

MAS retries failed loads on its own with a backoff. To drive retries yourself:

```tsx
Yodo1Mas.setAutoDelayIfLoadFail('interstitial', false);
```

### Server-to-server rewarded callbacks

MAS can send your server a `POST` when a user finishes a rewarded ad, so you
can grant the reward server-side, where a modified client can't fake it. Ask
MAS support to register your callback URL first. Three of the callback's macros
come from the app:

| Macro           | Set it with                                                              |
| --------------- | ------------------------------------------------------------------------ |
| `{USER_ID}`     | `userIdentifier` in `Yodo1Mas.initialize()`, or `setUserIdentifier()`     |
| `{PLACEMENT}`   | The second argument of `showAd`                                          |
| `{CUSTOM_DATA}` | The third argument of `showAd('rewarded', …)`, up to 8 KB                |

```tsx
await Yodo1Mas.initialize({ appKey, userIdentifier: currentUser.id });

// later, when offering the reward
await Yodo1Mas.showAd(
  'rewarded',
  'double_coins',
  JSON.stringify({ grantId: 'g_8f3a', coins: 200 })
);
```

Pass `userIdentifier` to `initialize` rather than calling `setUserIdentifier`
afterwards, so the ID is in place before MAS starts. Each value can be up to
8,192 characters.

On your server, check `{EVENT_TOKEN}`, which is `sha1(EVENT_ID + your event
key)`, and ignore any `{EVENT_ID}` you've already processed. Callbacks can
arrive a few minutes after the ad; `{TS}` is the impression time. **Keep the
event key on your server. Never ship it in the app.**

## Privacy

```tsx
Yodo1Mas.setGDPR(true);
Yodo1Mas.setCCPA(false);
Yodo1Mas.setCOPPA(false);
Yodo1Mas.setUserIdentifier('user-123');

const settings = await Yodo1Mas.getPrivacySettings();
```

Set these *before* `initialize()` — either through the initialize options or
directly — so the consent state reaches the networks at startup.

### Letting users change their consent

Google requires EEA users to be able to revisit their consent choice after the
first prompt, and the init-time flow gives no way back in. Wire this to a
"Privacy settings" entry in your app:

```tsx
import Yodo1Mas, { Yodo1MasUmpErrorCode } from 'react-native-yodo1';

const result = await Yodo1Mas.showUmpForExistingUser();

if (!result.ok && result.code === Yodo1MasUmpErrorCode.notEuGeography) {
  // Nothing to show — hide the menu entry for this user.
}
```

It resolves either way: a user outside the EEA, or UMP being disabled in your
dashboard, is a normal outcome rather than an error. Check `ok` and compare
`code` against `Yodo1MasUmpErrorCode` (`disabled`, `notEuGeography`,
`admobIdMissing`, `consentFormError`, `attDenied`). It rejects only when the
call could not be made at all — on Android, no foreground activity.

## Debugging

```tsx
Yodo1Mas.showDebugger();       // MAS mediation debugger
Yodo1Mas.showPopupToReportAd(); // "report this ad" sheet
Yodo1Mas.getSdkVersion();
```

## License

MIT
