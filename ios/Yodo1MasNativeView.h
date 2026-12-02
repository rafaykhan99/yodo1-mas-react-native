#import <React/RCTViewComponentView.h>
#import <UIKit/UIKit.h>

NS_ASSUME_NONNULL_BEGIN

/**
 * Hosts a MAS `Yodo1MasNativeAdView` as an ordinary React Native view.
 *
 * MAS native ads are template based: the mediated network lays its small or
 * medium template out to fit the ad view's frame when the ad is requested. So
 * unlike the banner, this view cannot request an ad until React has given it
 * a size; loads are parked until the first non-empty layout.
 */
@interface Yodo1MasNativeView : RCTViewComponentView

@end

NS_ASSUME_NONNULL_END
