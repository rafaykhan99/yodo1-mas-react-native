# Next steps

State of play after v0.2.0, roughly in the order worth doing. Nothing here is
blocking use of the plugin — v0.2.0 installs and works — but the verification
gaps in particular are worth closing before this carries real ad revenue.

---

## Blocked on account recovery

- [ ] **Recover the npm account.** 2FA device and recovery codes are both gone.
      Sign in → at the 2FA prompt choose *"Use a recovery code or request a
      reset"* → *"Try recovering your account"* → *"Start Account Recovery"* →
      file a support ticket with issue *"Reset my two-factor authentication"*.
      **Link the GitHub account in the ticket** — npm calls it out for identity
      verification, and owning `rafaykhan99` plus this repo and
      `@rafaykhan021/mas-capacitor` is strong corroboration. Human review, so
      expect days.
- [ ] **Publish to npm** once recovered. `npm publish` uses the identical
      tarball already attached to the latest GitHub release — nothing is wasted.
- [ ] **Cut a patch release** at that point purely so the README install line points at
      the registry rather than the release URL.

---

## Restore local config

The repo is public, so live credentials were replaced with placeholders before
the first push. Your working copy has the placeholders too, which means **the
example app will not initialize until you put the real values back.**

- [ ] `example/App.tsx` — the two MAS app keys (they differ per platform; both
      are on your Yodo1 dashboard).
- [ ] `example/ios/Example/Info.plist` — `GADApplicationIdentifier`. Currently
      Google's public *test* ID, so the app builds but MAS will reject init
      with `APP_ID_UNVERIFIED`.
- [ ] Android needs no file edit. Pass the package name and AdMob ID as
      build flags instead:
      `./gradlew assembleRelease -PyodoApplicationId=… -PyodoAdmobAppId=ca-app-pub-…~…`

Keep these out of commits. If you want them persisted locally, a gitignored
`.env` read at build time is the cleanest option.

---

## Verification gaps

Ranked by how much risk they carry.

- [ ] **Drive the full-screen formats on a device.** Interstitial, rewarded and
      app-open compile, register and are wired to events, but have never
      actually been loaded or shown — banner is the only format that
      self-starts, so it is the only one runtime-proven. This is the largest
      untested surface.
- [ ] **Load a native ad on a device.** `<Yodo1MasNativeAd />` builds on both
      platforms but has not been filled at runtime. Things to check: the
      template fits the slot at 120 and 300 height, `Reload` swaps the
      creative, and the ad survives scrolling in and out of a list. It also
      needs native placements enabled for the app in the Yodo1 dashboard.
- [ ] **Run anything on Android at runtime.** The APK builds and contains all
      the right classes, but no device or emulator was ever available. Android
      has had zero runtime verification.
- [ ] **Verify the `fmt` patch still compiles.** The Podfile `post_install`
      hook was rewritten to flip `FMT_USE_CONSTEVAL` instead of editing the
      sites that read it; that build was cancelled before it finished. If Xcode
      reports `call to consteval function … is not a constant expression`, this
      is why.
- [ ] **Produce a signed iOS build.** Everything so far is simulator-only. A
      device build or `.ipa` needs your Apple team and a provisioning profile
      for `com.JamieParish.TheWanderer`.
- [ ] **Add `SKAdNetworkItems`** to `Info.plist` from the
      [MAS iOS guide](https://developers.yodo1.com/docs/sdk/guides/ios/integration).
      Attribution on iOS is degraded without it.

---

## Decisions for your MAS account

- [ ] **One banner at a time.** Your app profile rejects a second concurrent
      banner with `-600204`. The example mounts two (inline + anchored) and the
      second fails. Ask Yodo1 support to lift it, or design around one.
- [ ] **ironSource is excluded from Android builds.** Your network's DNS
      blackholes `android-sdk.is.com` as an ad domain, so the ironSource and
      TopOn adapters were dropped. Verify with
      `nslookup android-sdk.is.com` — if it returns `127.0.0.1`, switch
      resolver and set `yodo1IncludeIronSource=true` to get both back. You are
      currently leaving that demand source on the table.
- [ ] **Settle the consent story.** The example passes `gdpr: true` *and*
      `ump: 'enable'`, which is contradictory — the first asserts consent, the
      second collects it. Let the CMP own the answer in production.
- [ ] **Confirm the COPPA setting.** If The Wanderer is child-directed or in
      Google Play's Families programme, `coppa` must be `true`, and that
      materially changes which networks fill.

---

## Possible API additions

MAS supports these; the plugin does not surface them yet. None are required.

- [ ] Privacy dialog theming — `Yodo1MasUserPrivacyConfig`, six colours, both
      platforms.
- [ ] Personalized ads toggle — `setPersonalizedState` (Android) /
      `isPersonalizedState` (iOS). The correct lever for "user declined
      tracking", rather than misreporting GDPR consent.
- [ ] IAB TCF consent string — `getIABTCFString(key)`, useful for debugging
      what a CMP actually stored.
- [ ] `customData` on `showAd` — both platforms accept it alongside
      `placement`; only `placement` is currently plumbed through.
- [ ] UMP `NOT_SET` state — currently collapsed to enable/disable, losing the
      third option that defers to your dashboard.
- [ ] Rewarded interstitial — exists in MAS 4.18.2 and is unwrapped.
- [ ] Custom native ad layouts — `setLayoutId`/`setLayoutView` with a
      `Yodo1MasNativeAdViewBuilder`. The iOS header marks these "still in
      testing, do not use", so only the built-in templates are wrapped.

---

## Repo hygiene

- [ ] **CI.** A GitHub Actions workflow running `tsc`, `bob build` and the
      Android `assembleRelease` would catch the class of breakage that only
      showed up manually — the missing `modulesProvider`, the renamed Gradle
      project, the repositories script.
- [ ] **Decide on 1.0.0.** `0.x` honestly signals that full-screen formats
      are unproven on device. Bump once the verification gaps above close.
