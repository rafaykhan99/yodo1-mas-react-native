import { NativeEventEmitter } from 'react-native';
import NativeYodo1Mas from './specs/NativeYodo1Mas';
import type {
  BannerSize,
  EventSubscription,
  FullScreenAdType,
  Yodo1MasEventMap,
  Yodo1MasEventName,
  UmpFormResult,
  Yodo1MasInitOptions,
  Yodo1MasInitResult,
  Yodo1MasPrivacySettings,
} from './types';
import type { BannerAdSize } from './types';

export * from './types';
export {
  Yodo1MasBanner,
  type Yodo1MasBannerProps,
  type Yodo1MasBannerHandle,
} from './Yodo1MasBanner';
export {
  Yodo1MasNativeAd,
  DEFAULT_NATIVE_AD_HEIGHT,
  type Yodo1MasNativeAdProps,
  type Yodo1MasNativeAdHandle,
} from './Yodo1MasNativeAd';

const emitter = new NativeEventEmitter(NativeYodo1Mas as never);

/**
 * Initializes MAS. Every other call is a no-op until this resolves — the
 * banner component keeps track of this on its own and requests its ad as soon
 * as the SDK becomes ready, so it is safe to mount banners before init
 * completes.
 */
async function initialize(
  options: Yodo1MasInitOptions
): Promise<Yodo1MasInitResult> {
  if (!options?.appKey) {
    throw new Error('Yodo1Mas.initialize: `appKey` is required');
  }
  return (await NativeYodo1Mas.initialize(options)) as Yodo1MasInitResult;
}

function isInitialized(): boolean {
  return NativeYodo1Mas.isInitialized();
}

function getSdkVersion(): string {
  return NativeYodo1Mas.getSdkVersion();
}

// --- privacy ---------------------------------------------------------------

function setGDPR(consent: boolean): void {
  NativeYodo1Mas.setGDPR(consent);
}

function setCCPA(doNotSell: boolean): void {
  NativeYodo1Mas.setCCPA(doNotSell);
}

function setCOPPA(ageRestricted: boolean): void {
  NativeYodo1Mas.setCOPPA(ageRestricted);
}

function setUserIdentifier(identifier: string): void {
  NativeYodo1Mas.setUserIdentifier(identifier);
}

async function getPrivacySettings(): Promise<Yodo1MasPrivacySettings> {
  return (await NativeYodo1Mas.getPrivacySettings()) as Yodo1MasPrivacySettings;
}

/**
 * Re-presents Google's UMP consent form to a user who has already answered it.
 *
 * Wire this to a "Privacy settings" entry in your app: Google requires EEA
 * users to be able to change their consent after the initial prompt, and the
 * first-run flow (`ump: 'enable'` at init) does not provide a way back in.
 *
 * Resolves either way — a user outside the EEA, or UMP being disabled, is a
 * normal outcome rather than a failure, so check `ok` and inspect `code`
 * against {@link Yodo1MasUmpErrorCode}. It rejects only if the call itself
 * could not be made.
 */
async function showUmpForExistingUser(): Promise<UmpFormResult> {
  return (await NativeYodo1Mas.showUmpForExistingUser()) as UmpFormResult;
}

// --- full screen ads -------------------------------------------------------

async function loadAd(adType: FullScreenAdType): Promise<void> {
  await NativeYodo1Mas.loadAd(adType);
}

/**
 * Shows a loaded rewarded ad.
 *
 * `placement` is the placement name from the Yodo1 dashboard. It also fills
 * the `{PLACEMENT}` macro in server-to-server rewarded callbacks.
 *
 * `customData` is a string of up to 8 KB that fills the `{CUSTOM_DATA}` macro
 * in S2S rewarded callbacks, so your server can tie a reward to a specific
 * grant (an order ID, a level, a signed payload). Encode structured data
 * yourself, e.g. with `JSON.stringify`.
 */
function showAd(
  adType: 'rewarded',
  placement?: string,
  customData?: string
): Promise<void>;
/**
 * Shows a loaded full-screen ad.
 *
 * `placement` is the placement name from the Yodo1 dashboard. Custom data is
 * only accepted for `'rewarded'`, the one format MAS sends S2S callbacks for.
 */
function showAd(adType: FullScreenAdType, placement?: string): Promise<void>;
async function showAd(
  adType: FullScreenAdType,
  placement?: string,
  customData?: string
): Promise<void> {
  // The overloads already stop typed callers; this guards plain JS.
  if (customData && adType !== 'rewarded') {
    throw new Error(
      `Yodo1Mas.showAd: customData is only supported for 'rewarded' ads, not '${adType}'`
    );
  }
  await NativeYodo1Mas.showAd(adType, placement ?? '', customData ?? '');
}

async function isAdLoaded(adType: FullScreenAdType): Promise<boolean> {
  return NativeYodo1Mas.isAdLoaded(adType);
}

/**
 * When enabled (the default), MAS retries a failed load on its own with an
 * exponential backoff. Disable it if you want to drive retries yourself.
 */
function setAutoDelayIfLoadFail(
  adType: FullScreenAdType,
  enabled: boolean
): void {
  NativeYodo1Mas.setAutoDelayIfLoadFail(adType, enabled);
}

// --- banners ---------------------------------------------------------------

/**
 * Resolves the size a banner of `size` will occupy, in dp (Android) or points
 * (iOS).
 *
 * `containerWidth` only matters for the fluid formats; pass the width of the
 * view the banner will live in, or omit it to use the full screen width.
 */
async function getBannerSize(
  size: BannerAdSize,
  containerWidth?: number
): Promise<BannerSize> {
  return (await NativeYodo1Mas.getBannerSize(
    size,
    containerWidth ?? 0
  )) as BannerSize;
}

// --- tooling ---------------------------------------------------------------

/** Opens the MAS mediation debugger. Debug builds only. */
function showDebugger(): void {
  NativeYodo1Mas.showDebugger();
}

/** Opens the "report this ad" sheet for the ad currently on screen. */
function showPopupToReportAd(): void {
  NativeYodo1Mas.showPopupToReportAd();
}

// --- events ----------------------------------------------------------------

function addListener<E extends Yodo1MasEventName>(
  event: E,
  handler: (payload: Yodo1MasEventMap[E]) => void
): EventSubscription {
  return emitter.addListener(event, handler);
}

export const Yodo1Mas = {
  initialize,
  isInitialized,
  getSdkVersion,

  setGDPR,
  setCCPA,
  setCOPPA,
  setUserIdentifier,
  getPrivacySettings,
  showUmpForExistingUser,

  loadAd,
  showAd,
  isAdLoaded,
  setAutoDelayIfLoadFail,

  getBannerSize,

  showDebugger,
  showPopupToReportAd,

  addListener,
};

export default Yodo1Mas;
