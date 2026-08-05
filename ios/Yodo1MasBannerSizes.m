#import "Yodo1MasBannerSizes.h"

NSString *const Yodo1MasSizeBanner = @"banner";
NSString *const Yodo1MasSizeLargeBanner = @"largeBanner";
NSString *const Yodo1MasSizeMediumRectangle = @"mediumRectangle";
NSString *const Yodo1MasSizeSmartBanner = @"smartBanner";
NSString *const Yodo1MasSizeAdaptiveBanner = @"adaptiveBanner";

@implementation Yodo1MasBannerSizes

+ (Yodo1MasBannerAdSize)masSizeFromName:(NSString *)name {
  if ([name isEqualToString:Yodo1MasSizeLargeBanner]) {
    return Yodo1MasBannerAdSizeLargeBanner;
  }
  if ([name isEqualToString:Yodo1MasSizeMediumRectangle]) {
    return Yodo1MasBannerAdSizeIABMediumRectangle;
  }
  if ([name isEqualToString:Yodo1MasSizeSmartBanner]) {
    return Yodo1MasBannerAdSizeSmartBanner;
  }
  if ([name isEqualToString:Yodo1MasSizeAdaptiveBanner]) {
    return Yodo1MasBannerAdSizeAdaptiveBanner;
  }
  return Yodo1MasBannerAdSizeBanner;
}

+ (BOOL)isFluidSizeName:(NSString *)name {
  return [name isEqualToString:Yodo1MasSizeSmartBanner] ||
         [name isEqualToString:Yodo1MasSizeAdaptiveBanner];
}

+ (CGSize)expectedSizeForName:(NSString *)name containerWidth:(CGFloat)containerWidth {
  Yodo1MasBannerAdSize masSize = [self masSizeFromName:name];
  CGSize size = [Yodo1MasBanner sizeFromAdSize:masSize];

  if (size.height <= 0) {
    size = [self fallbackSizeForName:name];
  }

  if ([self isFluidSizeName:name]) {
    CGFloat width = containerWidth > 0 ? containerWidth : [self screenWidth];
    if (size.width <= 0) {
      size.width = width;
    }
    // Fluid formats own their container's width; only the height is MAS's call.
    size.width = width;
  } else if (size.width <= 0) {
    size.width = [self fallbackSizeForName:name].width;
  }

  return size;
}

+ (CGSize)fallbackSizeForName:(NSString *)name {
  if ([name isEqualToString:Yodo1MasSizeLargeBanner]) {
    return CGSizeMake(320, 100);
  }
  if ([name isEqualToString:Yodo1MasSizeMediumRectangle]) {
    return CGSizeMake(300, 250);
  }
  if ([name isEqualToString:Yodo1MasSizeSmartBanner]) {
    return CGSizeMake([self screenWidth], [Yodo1MasBanner isPad] ? 90 : 50);
  }
  if ([name isEqualToString:Yodo1MasSizeAdaptiveBanner]) {
    // Anchored adaptive banners are 15% of the screen height, clamped to the
    // 50–90pt band the networks actually serve.
    CGFloat height = round(UIScreen.mainScreen.bounds.size.height * 0.15);
    return CGSizeMake([self screenWidth], MAX(50, MIN(height, 90)));
  }
  return CGSizeMake(320, 50);
}

+ (CGFloat)screenWidth {
  return UIScreen.mainScreen.bounds.size.width;
}

@end
