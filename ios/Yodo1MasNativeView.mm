#import "Yodo1MasNativeView.h"
#import "Yodo1MasInitGate.h"

#import <React/RCTConversions.h>
#import <react/renderer/components/RNYodo1MasSpec/ComponentDescriptors.h>
#import <react/renderer/components/RNYodo1MasSpec/EventEmitters.h>
#import <react/renderer/components/RNYodo1MasSpec/Props.h>
#import <react/renderer/components/RNYodo1MasSpec/RCTComponentViewHelpers.h>

#import <Yodo1MasCore/Yodo1Mas.h>

#include <string>

using namespace facebook::react;

static std::string Yodo1MasNativeStdString(NSString *_Nullable value) {
  return value.length > 0 ? std::string(value.UTF8String) : std::string();
}

static std::string Yodo1MasNativeErrorMessage(NSError *_Nullable error) {
  NSString *message = error.localizedDescription;
  return Yodo1MasNativeStdString(message.length > 0 ? message : @"Unknown error");
}

@interface Yodo1MasNativeView () <RCTYodo1MasNativeViewViewProtocol,
                                  Yodo1MasNativeAdViewDelegate,
                                  Yodo1MasNativeAdRevenueDelegate>
@end

@implementation Yodo1MasNativeView {
  Yodo1MasNativeAdView *_adView;

  NSString *_placement;
  NSString *_customData;
  UIColor *_adBackgroundColor;
  BOOL _autoLoad;

  BOOL _requestDirty;
  BOOL _pendingLoad;
  id _initGateToken;
}

+ (ComponentDescriptorProvider)componentDescriptorProvider {
  return concreteComponentDescriptorProvider<Yodo1MasNativeViewComponentDescriptor>();
}

- (instancetype)initWithFrame:(CGRect)frame {
  if (self = [super initWithFrame:frame]) {
    static const auto defaultProps = std::make_shared<const Yodo1MasNativeViewProps>();
    _props = defaultProps;
    [self resetState];
  }
  return self;
}

- (void)resetState {
  _placement = @"";
  _customData = nil;
  _adBackgroundColor = nil;
  _autoLoad = YES;
  _requestDirty = YES;
  _pendingLoad = NO;
  _initGateToken = nil;
}

#pragma mark - Props

- (void)updateProps:(const Props::Shared &)props oldProps:(const Props::Shared &)oldProps {
  const auto &newProps = *std::static_pointer_cast<const Yodo1MasNativeViewProps>(props);

  NSString *nextPlacement = RCTNSStringFromStringNilIfEmpty(newProps.placement) ?: @"";
  if (![nextPlacement isEqualToString:_placement]) {
    _placement = nextPlacement;
    _requestDirty = YES;
  }

  NSString *nextCustomData = RCTNSStringFromStringNilIfEmpty(newProps.customData);
  if (nextCustomData != _customData && ![nextCustomData isEqualToString:_customData]) {
    _customData = nextCustomData;
    _requestDirty = YES;
  }

  // Applied in place: the colour is a paint property, not part of the request.
  UIColor *nextColor = RCTUIColorFromSharedColor(newProps.adBackgroundColor);
  if (nextColor != _adBackgroundColor && ![nextColor isEqual:_adBackgroundColor]) {
    _adBackgroundColor = nextColor;
    if (_adView != nil) {
      _adView.adBackgroundColor = _adBackgroundColor ?: [UIColor clearColor];
    }
  }

  if (newProps.autoLoad != _autoLoad) {
    _autoLoad = newProps.autoLoad;
    _requestDirty = YES;
  }

  [super updateProps:props oldProps:oldProps];
}

/**
 * Applies a batch of prop updates in one go, once React has finished the
 * transaction, so that a placement change and a custom data change in the same
 * render only request one ad.
 */
- (void)finalizeUpdates:(RNComponentViewUpdateMask)updateMask {
  [super finalizeUpdates:updateMask];

  if (!_requestDirty) {
    return;
  }
  _requestDirty = NO;

  if (_autoLoad) {
    [self loadAd];
  }
}

- (void)prepareForRecycle {
  [self destroyAd];
  [self resetState];
  [super prepareForRecycle];
}

#pragma mark - Commands

- (void)handleCommand:(const NSString *)commandName args:(const NSArray *)args {
  RCTYodo1MasNativeViewHandleCommand(self, commandName, args);
}

/** Requests a fresh ad, replacing any current one, once the view has a size. */
- (void)loadAd {
  _pendingLoad = YES;
  [self tryLoad];
}

- (void)tryLoad {
  if (!_pendingLoad) {
    return;
  }
  if (CGRectIsEmpty(self.bounds)) {
    return; // layoutSubviews retries
  }

  if (![Yodo1MasInitGate isInitialized]) {
    if (_initGateToken != nil) {
      return;
    }
    __weak __typeof(self) weakSelf = self;
    _initGateToken = [Yodo1MasInitGate awaitInitialization:^{
      __strong __typeof(weakSelf) strongSelf = weakSelf;
      if (strongSelf == nil) {
        return;
      }
      strongSelf->_initGateToken = nil;
      [strongSelf tryLoad];
    }];
    return;
  }

  _pendingLoad = NO;
  [self buildAdView];
  [_adView loadAd];
}

- (void)destroyAd {
  _pendingLoad = NO;
  [self releaseAdView];
}

- (void)releaseAdView {
  [Yodo1MasInitGate cancel:_initGateToken];
  _initGateToken = nil;

  if (_adView != nil) {
    _adView.adDelegate = nil;
    _adView.adRevenueDelegate = nil;
    [_adView destroy];
    [_adView removeFromSuperview];
    _adView = nil;
  }
}

/**
 * The SDK only lets an ad view load once, so every request gets a fresh view
 * sized to the current bounds: the network fits its template to that frame.
 */
- (void)buildAdView {
  [self releaseAdView];

  Yodo1MasNativeAdView *adView = [[Yodo1MasNativeAdView alloc] initWithFrame:self.bounds];
  adView.adDelegate = self;
  adView.adRevenueDelegate = self;
  if (_placement.length > 0) {
    [adView setAdPlacement:_placement];
  }
  if (_customData != nil) {
    [adView setCustomData:_customData];
  }
  if (_adBackgroundColor != nil) {
    adView.adBackgroundColor = _adBackgroundColor;
  }

  [self addSubview:adView];
  _adView = adView;
}

#pragma mark - Layout

- (void)layoutSubviews {
  [super layoutSubviews];
  _adView.frame = self.bounds;
  [self tryLoad];
}

#pragma mark - Native ad delegates

- (void)onNativeAdLoaded:(__unused Yodo1MasNativeAdView *)view {
  if (!_eventEmitter) {
    return;
  }
  CGSize size = self.bounds.size;
  std::static_pointer_cast<const Yodo1MasNativeViewEventEmitter>(_eventEmitter)
      ->onAdLoaded({.width = size.width,
                    .height = size.height,
                    .placement = Yodo1MasNativeStdString(_placement)});
}

- (void)onNativeAdFailedToLoad:(__unused Yodo1MasNativeAdView *)view
                     withError:(Yodo1MasError *)error {
  if (!_eventEmitter) {
    return;
  }
  std::static_pointer_cast<const Yodo1MasNativeViewEventEmitter>(_eventEmitter)
      ->onAdFailedToLoad({.code = (double)error.code,
                          .message = Yodo1MasNativeErrorMessage(error),
                          .placement = Yodo1MasNativeStdString(_placement)});
}

// Added to the (optional) delegate protocol in MAS 4.18.2; older SDKs never
// call it.
- (void)onNativeAdClicked:(__unused Yodo1MasNativeAdView *)view {
  if (!_eventEmitter) {
    return;
  }
  std::static_pointer_cast<const Yodo1MasNativeViewEventEmitter>(_eventEmitter)
      ->onAdClicked({.placement = Yodo1MasNativeStdString(_placement)});
}

- (void)onNativeAdPayRevenue:(__unused Yodo1MasNativeAdView *)ad
                 withAdValue:(Yodo1MasAdValue *)adValue {
  if (!_eventEmitter) {
    return;
  }
  std::static_pointer_cast<const Yodo1MasNativeViewEventEmitter>(_eventEmitter)
      ->onAdRevenuePaid({.revenue = adValue ? adValue.revenue : 0,
                         .currency = Yodo1MasNativeStdString(adValue.currency),
                         .precision = Yodo1MasNativeStdString(adValue.revenuePrecision),
                         .network = Yodo1MasNativeStdString(adValue.networkName),
                         .placement = Yodo1MasNativeStdString(_placement)});
}

- (void)dealloc {
  [Yodo1MasInitGate cancel:_initGateToken];
}

@end

Class<RCTComponentViewProtocol> Yodo1MasNativeViewCls(void) {
  return [Yodo1MasNativeView class];
}
