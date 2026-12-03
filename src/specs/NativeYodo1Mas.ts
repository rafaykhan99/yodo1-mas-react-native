import type { TurboModule } from 'react-native';
import { TurboModuleRegistry } from 'react-native';
import type { UnsafeObject } from 'react-native/Libraries/Types/CodegenTypes';

export interface Spec extends TurboModule {
  // --- lifecycle -----------------------------------------------------------
  /** `options`: { appKey, gdpr?, ccpa?, coppa?, userIdentifier?, enableUserPrivacyDialog?, ump? } */
  initialize(options: UnsafeObject): Promise<UnsafeObject>;
  isInitialized(): boolean;
  getSdkVersion(): string;

  // --- privacy -------------------------------------------------------------
  setGDPR(consent: boolean): void;
  setCCPA(doNotSell: boolean): void;
  setCOPPA(ageRestricted: boolean): void;
  setUserIdentifier(identifier: string): void;
  getPrivacySettings(): Promise<UnsafeObject>;
  /** Re-presents Google's UMP consent form to a user who already answered it. */
  showUmpForExistingUser(): Promise<UnsafeObject>;

  // --- full screen ads -----------------------------------------------------
  /** `adType`: 'interstitial' | 'rewarded' | 'appOpen' */
  loadAd(adType: string): Promise<void>;
  /**
   * Pass an empty string for `placement` to use the default placement, and for
   * `customData` to attach none. `customData` is only honoured for 'rewarded'.
   */
  showAd(adType: string, placement: string, customData: string): Promise<void>;
  isAdLoaded(adType: string): Promise<boolean>;
  setAutoDelayIfLoadFail(adType: string, enabled: boolean): void;

  // --- banners -------------------------------------------------------------
  /**
   * Resolves the point size a banner of `size` will occupy.
   * `containerWidth` is the available width in dp/points; pass 0 to use the
   * full screen width. Only meaningful for adaptive/smart banners.
   */
  getBannerSize(size: string, containerWidth: number): Promise<UnsafeObject>;

  // --- tooling -------------------------------------------------------------
  showDebugger(): void;
  showPopupToReportAd(): void;

  // --- NativeEventEmitter plumbing ----------------------------------------
  addListener(eventName: string): void;
  removeListeners(count: number): void;
}

export default TurboModuleRegistry.getEnforcing<Spec>('Yodo1Mas');
