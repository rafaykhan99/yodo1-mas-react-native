#import "Yodo1MasModule.h"
#import "Yodo1MasBannerSizes.h"
#import "Yodo1MasInitGate.h"

#import <RNYodo1MasSpec/RNYodo1MasSpec.h>
#import <Yodo1MasCore/Yodo1Mas.h>

static NSString *const kAdTypeInterstitial = @"interstitial";
static NSString *const kAdTypeRewarded = @"rewarded";
static NSString *const kAdTypeAppOpen = @"appOpen";

static NSString *const kErrNotInitialized = @"E_NOT_INITIALIZED";
static NSString *const kErrBadAdType = @"E_BAD_AD_TYPE";
static NSString *const kErrInitFailed = @"E_INIT_FAILED";

@interface Yodo1MasModule () <NativeYodo1MasSpec,
                              Yodo1MasInterstitialDelegate,
                              Yodo1MasInterstitialAdRevenueDelegate,
                              Yodo1MasRewardDelegate,
                              Yodo1MasRewardAdRevenueDelegate,
                              Yodo1MasAppOpenAdDelegate,
                              Yodo1MasAppOpenAdRevenueDelegate>
@end

@implementation Yodo1MasModule {
  BOOL _hasListeners;
  BOOL _delegatesAttached;
}

RCT_EXPORT_MODULE(Yodo1Mas)

+ (BOOL)requiresMainQueueSetup {
  return YES;
}

- (dispatch_queue_t)methodQueue {
  // Every MAS entry point touches UIKit.
  return dispatch_get_main_queue();
}

#pragma mark - Events

- (NSArray<NSString *> *)supportedEvents {
  return @[
    @"initialized",
    @"initFailed",
    @"adLoaded",
    @"adFailedToLoad",
    @"adOpened",
    @"adFailedToOpen",
    @"adClosed",
    @"adRewardEarned",
    @"adRevenuePaid",
  ];
}

- (void)startObserving {
  _hasListeners = YES;
}

- (void)stopObserving {
  _hasListeners = NO;
}

- (void)emit:(NSString *)name body:(nullable NSDictionary *)body {
  if (!_hasListeners) {
    return;
  }
  [self sendEventWithName:name body:body];
}

#pragma mark - Lifecycle

- (void)initialize:(NSDictionary *)options
           resolve:(RCTPromiseResolveBlock)resolve
            reject:(RCTPromiseRejectBlock)reject {
  NSString *appKey = options[@"appKey"];
  if (![appKey isKindOfClass:[NSString class]] ||
      appKey.length == 0) {
    reject(kErrInitFailed, @"`appKey` is required", nil);
    return;
  }

  Yodo1Mas *mas = [Yodo1Mas sharedInstance];
  if (options[@"gdpr"] != nil) {
    mas.isGDPRUserConsent = [options[@"gdpr"] boolValue];
  }
  if (options[@"ccpa"] != nil) {
    mas.isCCPADoNotSell = [options[@"ccpa"] boolValue];
  }
  if (options[@"coppa"] != nil) {
    mas.isCOPPAAgeRestricted = [options[@"coppa"] boolValue];
  }
  if ([options[@"userIdentifier"] isKindOfClass:[NSString class]]) {
    mas.userIdentifier = options[@"userIdentifier"];
  }

  [self applyBuildConfigFromOptions:options];

  [self attachAdDelegates];

  __weak __typeof(self) weakSelf = self;
  [mas initMasWithAppKey:appKey
      successfulHandler:^(Yodo1MasSdkConfiguration *configuration) {
        NSDictionary *payload = @{
          @"initialized" : @YES,
          @"userAge" : @(configuration.userAge),
          @"consentFlowUserGeography" :
              [Yodo1MasModule geographyName:configuration.consentFlowUserGeography],
          @"attTrackingStatus" :
              [Yodo1MasModule attStatusName:configuration.attrackingStatus],
        };

        // Release any banner views that mounted before the SDK was ready.
        [Yodo1MasInitGate markInitialized];

        [weakSelf emit:@"initialized" body:payload];
        resolve(payload);
      }
      failHandler:^(Yodo1MasError *error) {
        [Yodo1MasInitGate markUninitialized];
        [weakSelf emit:@"initFailed" body:[Yodo1MasModule errorPayload:error]];
        reject(kErrInitFailed, [Yodo1MasModule describe:error], error);
      }];
}

- (void)applyBuildConfigFromOptions:(NSDictionary *)options {
  BOOL hasUmp = options[@"ump"] != nil;
  BOOL hasDialog = options[@"enableUserPrivacyDialog"] != nil;
  BOOL hasAgreement = [options[@"userAgreementUrl"] isKindOfClass:[NSString class]];
  BOOL hasPolicy = [options[@"privacyPolicyUrl"] isKindOfClass:[NSString class]];
  BOOL hasAtt = options[@"enableATTAuthorization"] != nil;

  if (!hasUmp && !hasDialog && !hasAgreement && !hasPolicy && !hasAtt) {
    return;
  }

  Yodo1MasAdBuildConfig *config = [Yodo1MasAdBuildConfig instance];
  if (hasUmp) {
    config.enableUserMessageingPlatform = [options[@"ump"] isEqual:@"enable"]
        ? Yodo1MasUMPStateEnable
        : Yodo1MasUMPStateDisable;
  }
  if (hasDialog) {
    config.enableUserPrivacyDialog = [options[@"enableUserPrivacyDialog"] boolValue];
  }
  if (hasAgreement) {
    config.userAgreementUrl = options[@"userAgreementUrl"];
  }
  if (hasPolicy) {
    config.privacyPolicyUrl = options[@"privacyPolicyUrl"];
  }
  if (hasAtt) {
    config.enableATTAuthorization = [options[@"enableATTAuthorization"] boolValue];
  }
  [[Yodo1Mas sharedInstance] setAdBuildConfig:config];
}

- (NSNumber *)isInitialized {
  return @([[Yodo1Mas sharedInstance] isInitialized]);
}

- (NSString *)getSdkVersion {
  return [Yodo1Mas sdkVersion] ?: @"";
}

#pragma mark - Privacy

- (void)setGDPR:(BOOL)consent {
  [Yodo1Mas sharedInstance].isGDPRUserConsent = consent;
}

- (void)setCCPA:(BOOL)doNotSell {
  [Yodo1Mas sharedInstance].isCCPADoNotSell = doNotSell;
}

- (void)setCOPPA:(BOOL)ageRestricted {
  [Yodo1Mas sharedInstance].isCOPPAAgeRestricted = ageRestricted;
}

- (void)setUserIdentifier:(NSString *)identifier {
  [Yodo1Mas sharedInstance].userIdentifier = identifier;
}

- (void)getPrivacySettings:(RCTPromiseResolveBlock)resolve
                    reject:(__unused RCTPromiseRejectBlock)reject {
  Yodo1Mas *mas = [Yodo1Mas sharedInstance];
  resolve(@{
    @"gdprUserConsent" : @(mas.isGDPRUserConsent),
    @"ccpaDoNotSell" : @(mas.isCCPADoNotSell),
    @"coppaAgeRestricted" : @(mas.isCOPPAAgeRestricted),
    @"userIdentifier" : mas.userIdentifier ?: [NSNull null],
  });
}

- (void)showUmpForExistingUser:(RCTPromiseResolveBlock)resolve
                        reject:(__unused RCTPromiseRejectBlock)reject {
  // The handler may fire more than once on rapid re-entry; a promise can only
  // settle once, so guard it rather than letting the second call be swallowed.
  __block BOOL settled = NO;

  [[Yodo1Mas sharedInstance] showUmpForExistingUser:^(Yodo1MasError *_Nullable error) {
    if (settled) {
      return;
    }
    settled = YES;

    NSMutableDictionary *payload = [NSMutableDictionary dictionary];
    // A nil error means the form completed cleanly.
    payload[@"ok"] = @(error == nil);
    if (error != nil) {
      payload[@"code"] = @(error.code);
      payload[@"message"] = [Yodo1MasModule describe:error];
    }
    resolve(payload);
  }];
}

#pragma mark - Full screen ads

- (nullable Yodo1MasFullScreenAdBase *)adForType:(NSString *)adType {
  if ([adType isEqualToString:kAdTypeInterstitial]) {
    return [Yodo1MasInterstitialAd sharedInstance];
  }
  if ([adType isEqualToString:kAdTypeRewarded]) {
    return [Yodo1MasRewardAd sharedInstance];
  }
  if ([adType isEqualToString:kAdTypeAppOpen]) {
    return [Yodo1MasAppOpenAd sharedInstance];
  }
  return nil;
}

- (void)loadAd:(NSString *)adType
       resolve:(RCTPromiseResolveBlock)resolve
        reject:(RCTPromiseRejectBlock)reject {
  if (![[Yodo1Mas sharedInstance] isInitialized]) {
    reject(kErrNotInitialized, @"MAS is not initialized. Await Yodo1Mas.initialize() first.", nil);
    return;
  }

  Yodo1MasFullScreenAdBase *ad = [self adForType:adType];
  if (ad == nil) {
    reject(kErrBadAdType, [NSString stringWithFormat:@"Unsupported adType: %@", adType], nil);
    return;
  }

  [ad loadAd];
  resolve(nil);
}

- (void)showAd:(NSString *)adType
     placement:(NSString *)placement
    customData:(NSString *)customData
       resolve:(RCTPromiseResolveBlock)resolve
        reject:(RCTPromiseRejectBlock)reject {
  if (![[Yodo1Mas sharedInstance] isInitialized]) {
    reject(kErrNotInitialized, @"MAS is not initialized. Await Yodo1Mas.initialize() first.", nil);
    return;
  }

  Yodo1MasFullScreenAdBase *ad = [self adForType:adType];
  if (ad == nil) {
    reject(kErrBadAdType, [NSString stringWithFormat:@"Unsupported adType: %@", adType], nil);
    return;
  }

  // JS sends @"" for "not set"; the SDK takes nil for that.
  NSString *trimmedPlacement =
      [placement stringByTrimmingCharactersInSet:[NSCharacterSet whitespaceCharacterSet]];
  NSString *placementOrNil = trimmedPlacement.length > 0 ? placement : nil;

  // Custom data exists to fill {CUSTOM_DATA} in S2S rewarded callbacks, so it
  // is only forwarded for rewarded ads. The JS layer already rejects it for
  // the other types; this is the backstop.
  BOOL isRewarded = [adType isEqualToString:kAdTypeRewarded];
  if (isRewarded && customData.length > 0) {
    [ad showAdWithPlacement:placementOrNil customData:customData];
  } else if (placementOrNil != nil) {
    [ad showAdWithPlacement:placementOrNil];
  } else {
    [ad showAd];
  }
  resolve(nil);
}

- (void)isAdLoaded:(NSString *)adType
           resolve:(RCTPromiseResolveBlock)resolve
            reject:(RCTPromiseRejectBlock)reject {
  Yodo1MasFullScreenAdBase *ad = [self adForType:adType];
  if (ad == nil) {
    reject(kErrBadAdType, [NSString stringWithFormat:@"Unsupported adType: %@", adType], nil);
    return;
  }
  resolve(@([ad isLoaded]));
}

- (void)setAutoDelayIfLoadFail:(NSString *)adType enabled:(BOOL)enabled {
  // Unknown formats are ignored: this is a fire-and-forget setter.
  [self adForType:adType].autoDelayIfLoadFail = enabled;
}

#pragma mark - Banners

- (void)getBannerSize:(NSString *)size
       containerWidth:(double)containerWidth
              resolve:(RCTPromiseResolveBlock)resolve
               reject:(__unused RCTPromiseRejectBlock)reject {
  CGSize resolved = [Yodo1MasBannerSizes expectedSizeForName:size
                                              containerWidth:(CGFloat)containerWidth];
  resolve(@{@"width" : @(resolved.width), @"height" : @(resolved.height)});
}

#pragma mark - Tooling

- (void)showDebugger {
  [[Yodo1Mas sharedInstance] showDebugger];
}

- (void)showPopupToReportAd {
  [[Yodo1Mas sharedInstance] showPopupToReportAd];
}

#pragma mark - Ad delegates

- (void)attachAdDelegates {
  if (_delegatesAttached) {
    return;
  }
  _delegatesAttached = YES;

  [Yodo1MasInterstitialAd sharedInstance].adDelegate = self;
  [Yodo1MasInterstitialAd sharedInstance].adRevenueDelegate = self;
  [Yodo1MasRewardAd sharedInstance].adDelegate = self;
  [Yodo1MasRewardAd sharedInstance].adRevenueDelegate = self;
  [Yodo1MasAppOpenAd sharedInstance].adDelegate = self;
  [Yodo1MasAppOpenAd sharedInstance].adRevenueDelegate = self;
}

- (void)onInterstitialAdLoaded:(__unused Yodo1MasInterstitialAd *)ad {
  [self emit:@"adLoaded" body:@{@"adType" : kAdTypeInterstitial}];
}

- (void)onInterstitialAdFailedToLoad:(__unused Yodo1MasInterstitialAd *)ad
                           withError:(Yodo1MasError *)error {
  [self emit:@"adFailedToLoad" body:[Yodo1MasModule adErrorPayload:kAdTypeInterstitial error:error]];
}

- (void)onInterstitialAdOpened:(__unused Yodo1MasInterstitialAd *)ad {
  [self emit:@"adOpened" body:@{@"adType" : kAdTypeInterstitial}];
}

- (void)onInterstitialAdFailedToOpen:(__unused Yodo1MasInterstitialAd *)ad
                           withError:(Yodo1MasError *)error {
  [self emit:@"adFailedToOpen" body:[Yodo1MasModule adErrorPayload:kAdTypeInterstitial error:error]];
}

- (void)onInterstitialAdClosed:(__unused Yodo1MasInterstitialAd *)ad {
  [self emit:@"adClosed" body:@{@"adType" : kAdTypeInterstitial}];
}

- (void)onInterstitialAdPayRevenue:(__unused Yodo1MasInterstitialAd *)ad
                       withAdValue:(Yodo1MasAdValue *)adValue {
  [self emit:@"adRevenuePaid" body:[Yodo1MasModule revenuePayload:kAdTypeInterstitial value:adValue]];
}

- (void)onRewardAdLoaded:(__unused Yodo1MasRewardAd *)ad {
  [self emit:@"adLoaded" body:@{@"adType" : kAdTypeRewarded}];
}

- (void)onRewardAdFailedToLoad:(__unused Yodo1MasRewardAd *)ad withError:(Yodo1MasError *)error {
  [self emit:@"adFailedToLoad" body:[Yodo1MasModule adErrorPayload:kAdTypeRewarded error:error]];
}

- (void)onRewardAdOpened:(__unused Yodo1MasRewardAd *)ad {
  [self emit:@"adOpened" body:@{@"adType" : kAdTypeRewarded}];
}

- (void)onRewardAdFailedToOpen:(__unused Yodo1MasRewardAd *)ad withError:(Yodo1MasError *)error {
  [self emit:@"adFailedToOpen" body:[Yodo1MasModule adErrorPayload:kAdTypeRewarded error:error]];
}

- (void)onRewardAdClosed:(__unused Yodo1MasRewardAd *)ad {
  [self emit:@"adClosed" body:@{@"adType" : kAdTypeRewarded}];
}

- (void)onRewardAdEarned:(__unused Yodo1MasRewardAd *)ad {
  [self emit:@"adRewardEarned" body:@{@"adType" : kAdTypeRewarded}];
}

- (void)onRewardAdPayRevenue:(__unused Yodo1MasRewardAd *)ad
                 withAdValue:(Yodo1MasAdValue *)adValue {
  [self emit:@"adRevenuePaid" body:[Yodo1MasModule revenuePayload:kAdTypeRewarded value:adValue]];
}

- (void)onAppOpenAdLoaded:(__unused Yodo1MasAppOpenAd *)ad {
  [self emit:@"adLoaded" body:@{@"adType" : kAdTypeAppOpen}];
}

- (void)onAppOpenAdFailedToLoad:(__unused Yodo1MasAppOpenAd *)ad withError:(Yodo1MasError *)error {
  [self emit:@"adFailedToLoad" body:[Yodo1MasModule adErrorPayload:kAdTypeAppOpen error:error]];
}

- (void)onAppOpenAdOpened:(__unused Yodo1MasAppOpenAd *)ad {
  [self emit:@"adOpened" body:@{@"adType" : kAdTypeAppOpen}];
}

- (void)onAppOpenAdFailedToOpen:(__unused Yodo1MasAppOpenAd *)ad withError:(Yodo1MasError *)error {
  [self emit:@"adFailedToOpen" body:[Yodo1MasModule adErrorPayload:kAdTypeAppOpen error:error]];
}

- (void)onAppOpenAdClosed:(__unused Yodo1MasAppOpenAd *)ad {
  [self emit:@"adClosed" body:@{@"adType" : kAdTypeAppOpen}];
}

- (void)onAppOpenAdPayRevenue:(__unused Yodo1MasAppOpenAd *)ad
                  withAdValue:(Yodo1MasAdValue *)adValue {
  [self emit:@"adRevenuePaid" body:[Yodo1MasModule revenuePayload:kAdTypeAppOpen value:adValue]];
}

#pragma mark - Payload helpers

+ (NSDictionary *)errorPayload:(nullable Yodo1MasError *)error {
  return @{
    @"code" : @(error ? error.code : 0),
    @"message" : [self describe:error],
  };
}

+ (NSDictionary *)adErrorPayload:(NSString *)adType error:(nullable Yodo1MasError *)error {
  return @{
    @"adType" : adType,
    @"code" : @(error ? error.code : 0),
    @"message" : [self describe:error],
  };
}

+ (NSDictionary *)revenuePayload:(NSString *)adType value:(nullable Yodo1MasAdValue *)value {
  return @{
    @"adType" : adType,
    @"revenue" : @(value ? value.revenue : 0),
    @"currency" : value.currency ?: @"",
    @"precision" : value.revenuePrecision ?: @"",
    @"network" : value.networkName ?: @"",
  };
}

+ (NSString *)describe:(nullable NSError *)error {
  return error.localizedDescription.length > 0 ? error.localizedDescription : @"Unknown error";
}

+ (NSString *)geographyName:(Yodo1MasConsentFlowUserGeography)geography {
  switch (geography) {
    case Yodo1MasConsentFlowUserGeographyGdpr:
      return @"GDPR";
    case Yodo1MasConsentFlowUserGeographyOther:
      return @"OTHER";
    case Yodo1MasConsentFlowUserGeographyUnknown:
    default:
      return @"UNKNOWN";
  }
}

+ (NSString *)attStatusName:(Yodo1MasATTrackingStatus)status {
  switch (status) {
    case Yodo1MasATTrackingStatusAuthorized:
      return @"authorized";
    case Yodo1MasATTrackingStatusDenied:
      return @"denied";
    case Yodo1MasATTrackingStatusRestricted:
      return @"restricted";
    case Yodo1MasATTrackingStatusNotDetermined:
      return @"notDetermined";
    case Yodo1MasATTrackingStatusSystemLow:
    default:
      return @"unavailable";
  }
}

#pragma mark - TurboModule

- (std::shared_ptr<facebook::react::TurboModule>)getTurboModule:
    (const facebook::react::ObjCTurboModule::InitParams &)params {
  return std::make_shared<facebook::react::NativeYodo1MasSpecJSI>(params);
}

@end
