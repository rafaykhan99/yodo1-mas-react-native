#import <React/RCTViewComponentView.h>
#import <UIKit/UIKit.h>

NS_ASSUME_NONNULL_BEGIN

/**
 * Hosts a `Yodo1MasBannerAdView` as an ordinary React Native view.
 *
 * MAS exposes its banner as a plain `UIView`, so the banner can live anywhere
 * in the React tree — inside a scroll view, a flex row, an animated container —
 * rather than being pinned to a fixed screen edge with the (now deprecated)
 * `showBannerAdWithAlign:` API. The only thing the JS side needs from us is an
 * honest report of how much space the slot occupies, which is what
 * `onAdSizeChange` carries.
 */
@interface Yodo1MasBannerView : RCTViewComponentView

@end

NS_ASSUME_NONNULL_END
