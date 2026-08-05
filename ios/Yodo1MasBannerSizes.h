#import <Foundation/Foundation.h>
#import <UIKit/UIKit.h>
#import <Yodo1MasCore/Yodo1Mas.h>

NS_ASSUME_NONNULL_BEGIN

extern NSString *const Yodo1MasSizeBanner;
extern NSString *const Yodo1MasSizeLargeBanner;
extern NSString *const Yodo1MasSizeMediumRectangle;
extern NSString *const Yodo1MasSizeSmartBanner;
extern NSString *const Yodo1MasSizeAdaptiveBanner;

/**
 * Maps the JS banner size names onto MAS sizes and onto the space a banner of
 * that size occupies in points.
 *
 * React Native lays a view out before the network has anything to show, so the
 * banner has to declare its footprint up front. MAS exposes the authoritative
 * numbers through `+[Yodo1MasBanner sizeFromAdSize:]`; the fallbacks here only
 * cover the case where it returns an empty size.
 */
@interface Yodo1MasBannerSizes : NSObject

+ (Yodo1MasBannerAdSize)masSizeFromName:(nullable NSString *)name;

/** `YES` for the formats that stretch to their container's width. */
+ (BOOL)isFluidSizeName:(nullable NSString *)name;

/**
 * @param containerWidth width available to the banner, or `<= 0` to fall back
 *     to the full screen width. Only used by the fluid formats.
 */
+ (CGSize)expectedSizeForName:(nullable NSString *)name
               containerWidth:(CGFloat)containerWidth;

@end

NS_ASSUME_NONNULL_END
