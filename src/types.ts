/** Full-screen ad formats supported by MAS. */
export type FullScreenAdType = 'interstitial' | 'rewarded' | 'appOpen';

/**
 * Banner formats supported by MAS.
 *
 * - `banner`           320 x 50
 * - `largeBanner`      320 x 100
 * - `mediumRectangle`  300 x 250 (IAB MREC)
 * - `smartBanner`      full width, height chosen from the screen size
 * - `adaptiveBanner`   full width of the container, height chosen by the network
 */
export type BannerAdSize =
  | 'banner'
  | 'largeBanner'
  | 'mediumRectangle'
  | 'smartBanner'
  | 'adaptiveBanner';

export interface Yodo1MasInitOptions {
  /** MAS app key from the Yodo1 dashboard. */
  appKey: string;
  /** User granted GDPR consent. Defaults to the SDK default when omitted. */
  gdpr?: boolean;
  /** CCPA "do not sell my personal information". */
  ccpa?: boolean;
  /** COPPA age restricted user. */
  coppa?: boolean;
  /** Publisher-side user id forwarded to the mediated networks. */
  userIdentifier?: string;
  /** Show Google's User Messaging Platform consent flow. */
  ump?: 'enable' | 'disable';
  /** Show the built-in Yodo1 privacy dialog. */
  enableUserPrivacyDialog?: boolean;
  /** Overrides the built-in privacy dialog links. */
  userAgreementUrl?: string;
  privacyPolicyUrl?: string;
  /**
   * iOS only. Let MAS present the App Tracking Transparency prompt during
   * initialization. Requires `NSUserTrackingUsageDescription` in Info.plist.
   * Ignored on Android.
   */
  enableATTAuthorization?: boolean;
}

export interface Yodo1MasInitResult {
  initialized: boolean;
  /** Age reported by the SDK configuration, when available. */
  userAge?: number;
  /** `GDPR` | `OTHER` | `UNKNOWN`, when available. */
  consentFlowUserGeography?: string;
  /**
   * iOS only. `authorized` | `denied` | `restricted` | `notDetermined` |
   * `unavailable`.
   */
  attTrackingStatus?: string;
}

export interface Yodo1MasPrivacySettings {
  gdprUserConsent: boolean;
  ccpaDoNotSell: boolean;
  coppaAgeRestricted: boolean;
  userIdentifier: string | null;
}

export interface Yodo1MasAdError {
  code: number;
  message: string;
}

/** Error codes MAS reports from the UMP consent flow. */
export const Yodo1MasUmpErrorCode = {
  /** UMP is switched off for this app in the Yodo1 dashboard. */
  disabled: -700000,
  /** The user is outside the EEA, so there is no form to show. */
  notEuGeography: -700001,
  /** No AdMob application ID is configured in the app manifest / Info.plist. */
  admobIdMissing: -700002,
  /** Google's consent form failed to load or present. */
  consentFormError: -700003,
  /** iOS only: App Tracking Transparency was denied. */
  attDenied: -700004,
} as const;

export interface UmpFormResult {
  /** `true` when the form was presented and dismissed without an error. */
  ok: boolean;
  /** Present when `ok` is `false`. See {@link Yodo1MasUmpErrorCode}. */
  code?: number;
  message?: string;
}

export interface Yodo1MasAdValue {
  revenue: number;
  currency: string;
  precision: string;
  network: string;
}

export interface BannerSize {
  width: number;
  height: number;
}

/** Events emitted for the full-screen ad formats. */
export type Yodo1MasEventMap = {
  initialized: Yodo1MasInitResult;
  initFailed: Yodo1MasAdError;

  adLoaded: { adType: FullScreenAdType };
  adFailedToLoad: Yodo1MasAdError & { adType: FullScreenAdType };
  adOpened: { adType: FullScreenAdType; placement: string };
  adFailedToOpen: Yodo1MasAdError & {
    adType: FullScreenAdType;
    placement: string;
  };
  adClosed: { adType: FullScreenAdType; placement: string };
  adRewardEarned: { adType: 'rewarded'; placement: string };
  adRevenuePaid: Yodo1MasAdValue & { adType: FullScreenAdType };
};

export type Yodo1MasEventName = keyof Yodo1MasEventMap;

export interface EventSubscription {
  remove(): void;
}
