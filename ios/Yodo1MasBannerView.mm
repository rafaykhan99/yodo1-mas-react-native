#import "Yodo1MasBannerView.h"
#import "Yodo1MasBannerSizes.h"
#import "Yodo1MasInitGate.h"

#import <React/RCTConversions.h>
#import <react/renderer/components/RNYodo1MasSpec/ComponentDescriptors.h>
#import <react/renderer/components/RNYodo1MasSpec/EventEmitters.h>
#import <react/renderer/components/RNYodo1MasSpec/Props.h>
#import <react/renderer/components/RNYodo1MasSpec/RCTComponentViewHelpers.h>

#import <Yodo1MasCore/Yodo1Mas.h>

#include <string>

using namespace facebook::react;

static std::string Yodo1MasStdString(NSString *_Nullable value) {
  return value.length > 0 ? std::string(value.UTF8String) : std::string();
}

static std::string Yodo1MasErrorMessage(NSError *_Nullable error) {
  NSString *message = error.localizedDescription;
  return Yodo1MasStdString(message.length > 0 ? message : @"Unknown error");
}

@interface Yodo1MasBannerView () <RCTYodo1MasBannerViewViewProtocol,
                                  Yodo1MasBannerAdViewDelegate,
                                  Yodo1MasBannerAdRevenueDelegate>
@end

@implementation Yodo1MasBannerView {
  Yodo1MasBannerAdView *_adView;

  NSString *_sizeName;
  NSString *_placement;
  NSString *_customData;
  BOOL _autoLoad;

  BOOL _propsDirty;
  id _initGateToken;
  CGSize _reportedSize;
}

+ (ComponentDescriptorProvider)componentDescriptorProvider {
  return concreteComponentDescriptorProvider<Yodo1MasBannerViewComponentDescriptor>();
}

- (instancetype)initWithFrame:(CGRect)frame {
  if (self = [super initWithFrame:frame]) {
    static const auto defaultProps = std::make_shared<const Yodo1MasBannerViewProps>();
    _props = defaultProps;
    [self resetState];
  }
  return self;
}

- (void)resetState {
  _sizeName = Yodo1MasSizeBanner;
  _placement = @"";
  _customData = nil;
  _autoLoad = YES;
  _propsDirty = YES;
  _initGateToken = nil;
  _reportedSize = CGSizeZero;
}

#pragma mark - Props

- (void)updateProps:(const Props::Shared &)props oldProps:(const Props::Shared &)oldProps {
  const auto &newProps = *std::static_pointer_cast<const Yodo1MasBannerViewProps>(props);

  NSString *nextSize = RCTNSStringFromStringNilIfEmpty(newProps.size) ?: Yodo1MasSizeBanner;
  if (![nextSize isEqualToString:_sizeName]) {
    _sizeName = nextSize;
    _propsDirty = YES;
  }

  NSString *nextPlacement = RCTNSStringFromStringNilIfEmpty(newProps.placement) ?: @"";
  if (![nextPlacement isEqualToString:_placement]) {
    _placement = nextPlacement;
    _propsDirty = YES;
  }

  NSString *nextCustomData = RCTNSStringFromStringNilIfEmpty(newProps.customData);
  if (nextCustomData != _customData && ![nextCustomData isEqualToString:_customData]) {
    _customData = nextCustomData;
    _propsDirty = YES;
  }

  if (newProps.autoLoad != _autoLoad) {
    _autoLoad = newProps.autoLoad;
    _propsDirty = YES;
  }

  [super updateProps:props oldProps:oldProps];
}

/**
 * Applies a batch of prop updates in one go, once React has finished the
 * transaction, so that a size change and a placement change in the same render
 * only rebuild the ad view once.
 */
- (void)finalizeUpdates:(RNComponentViewUpdateMask)updateMask {
  [super finalizeUpdates:updateMask];

  if (!_propsDirty) {
    return;
  }
  _propsDirty = NO;

  [self rebuildAdView];
  [self emitExpectedSize];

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
  RCTYodo1MasBannerViewHandleCommand(self, commandName, args);
}

- (void)loadAd {
  if (_adView == nil) {
    [self rebuildAdView];
  }

  if ([Yodo1MasInitGate isInitialized]) {
    [Yodo1MasInitGate cancel:_initGateToken];
    _initGateToken = nil;
    [_adView loadAd];
    return;
  }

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
    [strongSelf->_adView loadAd];
  }];
}

- (void)destroyAd {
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

- (void)rebuildAdView {
  [self destroyAd];

  Yodo1MasBannerAdSize masSize = [Yodo1MasBannerSizes masSizeFromName:_sizeName];
  Yodo1MasBannerAdView *adView = [[Yodo1MasBannerAdView alloc] initWithPlacement:_placement
                                                                            size:masSize];
  adView.adDelegate = self;
  adView.adRevenueDelegate = self;
  if (_customData != nil) {
    [adView setCustomData:_customData];
  }

  [self addSubview:adView];
  _adView = adView;
  [self setNeedsLayout];
}

#pragma mark - Layout

- (void)layoutSubviews {
  [super layoutSubviews];

  if (_adView == nil) {
    return;
  }

  CGSize bounds = self.bounds.size;
  CGSize adSize = [Yodo1MasBannerSizes expectedSizeForName:_sizeName containerWidth:bounds.width];

  // Fixed formats keep their exact slot size and sit centred in whatever box
  // the JS style hands us; fluid formats take the full container width.
  CGFloat width = [Yodo1MasBannerSizes isFluidSizeName:_sizeName] ? bounds.width : adSize.width;
  CGFloat height = adSize.height;

  _adView.frame = CGRectMake(round((bounds.width - width) / 2),
                             round((bounds.height - height) / 2),
                             width,
                             height);
}

#pragma mark - Size reporting

/**
 * Publishes the slot size before any ad exists, so the surrounding layout
 * settles immediately instead of jumping when the network fills.
 */
- (void)emitExpectedSize {
  CGFloat containerWidth = self.bounds.size.width;
  CGSize size = [Yodo1MasBannerSizes expectedSizeForName:_sizeName containerWidth:containerWidth];
  [self emitSize:size];
}

- (void)emitSize:(CGSize)size {
  if (CGSizeEqualToSize(size, _reportedSize)) {
    return;
  }
  _reportedSize = size;

  if (!_eventEmitter) {
    return;
  }
  std::static_pointer_cast<const Yodo1MasBannerViewEventEmitter>(_eventEmitter)
      ->onAdSizeChange({.width = size.width, .height = size.height});
}

#pragma mark - Banner delegates

- (void)onBannerAdLoaded:(__unused Yodo1MasBannerAdView *)banner {
  [self setNeedsLayout];
  [self emitExpectedSize];

  if (!_eventEmitter) {
    return;
  }
  std::static_pointer_cast<const Yodo1MasBannerViewEventEmitter>(_eventEmitter)
      ->onAdLoaded({.width = _reportedSize.width,
                    .height = _reportedSize.height,
                    .placement = Yodo1MasStdString(_placement)});
}

- (void)onBannerAdFailedToLoad:(__unused Yodo1MasBannerAdView *)banner
                     withError:(Yodo1MasError *)error {
  if (!_eventEmitter) {
    return;
  }
  std::static_pointer_cast<const Yodo1MasBannerViewEventEmitter>(_eventEmitter)
      ->onAdFailedToLoad({.code = (double)error.code,
                          .message = Yodo1MasErrorMessage(error),
                          .placement = Yodo1MasStdString(_placement)});
}

- (void)onBannerAdOpened:(__unused Yodo1MasBannerAdView *)banner {
  if (!_eventEmitter) {
    return;
  }
  std::static_pointer_cast<const Yodo1MasBannerViewEventEmitter>(_eventEmitter)
      ->onAdOpened({.placement = Yodo1MasStdString(_placement)});
}

- (void)onBannerAdFailedToOpen:(__unused Yodo1MasBannerAdView *)banner
                     withError:(Yodo1MasError *)error {
  if (!_eventEmitter) {
    return;
  }
  std::static_pointer_cast<const Yodo1MasBannerViewEventEmitter>(_eventEmitter)
      ->onAdFailedToOpen({.code = (double)error.code,
                          .message = Yodo1MasErrorMessage(error),
                          .placement = Yodo1MasStdString(_placement)});
}

- (void)onBannerAdClosed:(__unused Yodo1MasBannerAdView *)banner {
  if (!_eventEmitter) {
    return;
  }
  std::static_pointer_cast<const Yodo1MasBannerViewEventEmitter>(_eventEmitter)
      ->onAdClosed({.placement = Yodo1MasStdString(_placement)});
}

- (void)onBannerAdPayRevenue:(__unused Yodo1MasBannerAdView *)ad
                 withAdValue:(Yodo1MasAdValue *)adValue {
  if (!_eventEmitter) {
    return;
  }
  std::static_pointer_cast<const Yodo1MasBannerViewEventEmitter>(_eventEmitter)
      ->onAdRevenuePaid({.revenue = adValue ? adValue.revenue : 0,
                         .currency = Yodo1MasStdString(adValue.currency),
                         .precision = Yodo1MasStdString(adValue.revenuePrecision),
                         .network = Yodo1MasStdString(adValue.networkName),
                         .placement = Yodo1MasStdString(_placement)});
}

- (void)dealloc {
  [Yodo1MasInitGate cancel:_initGateToken];
}

@end

Class<RCTComponentViewProtocol> Yodo1MasBannerViewCls(void) {
  return [Yodo1MasBannerView class];
}
