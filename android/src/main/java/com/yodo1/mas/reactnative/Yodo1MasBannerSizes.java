package com.yodo1.mas.reactnative;

import android.content.Context;
import android.content.res.Configuration;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.yodo1.mas.banner.Yodo1MasBannerAdSize;

/**
 * Maps the JS banner size names onto MAS sizes and, crucially, onto the amount
 * of space the banner is expected to take up in dp.
 *
 * <p>React Native lays a view out before the ad network has anything to show,
 * so the banner has to declare its footprint up front. These numbers are the
 * standard IAB / AdMob slot sizes MAS mediates; the view corrects itself from
 * the real measured size once an ad is filled.
 */
final class Yodo1MasBannerSizes {

  static final String BANNER = "banner";
  static final String LARGE_BANNER = "largeBanner";
  static final String MEDIUM_RECTANGLE = "mediumRectangle";
  static final String SMART_BANNER = "smartBanner";
  static final String ADAPTIVE_BANNER = "adaptiveBanner";

  private Yodo1MasBannerSizes() {}

  @NonNull
  static Yodo1MasBannerAdSize toMasSize(@Nullable String name) {
    if (name == null) return Yodo1MasBannerAdSize.Banner;
    switch (name) {
      case LARGE_BANNER:
        return Yodo1MasBannerAdSize.LargeBanner;
      case MEDIUM_RECTANGLE:
        return Yodo1MasBannerAdSize.IABMediumRectangle;
      case SMART_BANNER:
        return Yodo1MasBannerAdSize.SmartBanner;
      case ADAPTIVE_BANNER:
        return Yodo1MasBannerAdSize.AdaptiveBanner;
      case BANNER:
      default:
        return Yodo1MasBannerAdSize.Banner;
    }
  }

  static boolean isFluid(@Nullable String name) {
    return SMART_BANNER.equals(name) || ADAPTIVE_BANNER.equals(name);
  }

  /**
   * @param containerWidthDp width available to the banner, or {@code <= 0} to
   *     fall back to the full screen width. Only used by the fluid formats.
   * @return {@code {widthDp, heightDp}}
   */
  @NonNull
  static double[] expectedSizeDp(
      @NonNull Context context, @Nullable String name, double containerWidthDp) {
    switch (name == null ? BANNER : name) {
      case LARGE_BANNER:
        return new double[] {320, 100};
      case MEDIUM_RECTANGLE:
        return new double[] {300, 250};
      case SMART_BANNER:
        return new double[] {screenWidthDp(context), smartBannerHeightDp(context)};
      case ADAPTIVE_BANNER: {
        double width = containerWidthDp > 0 ? containerWidthDp : screenWidthDp(context);
        return new double[] {width, adaptiveBannerHeightDp(context)};
      }
      case BANNER:
      default:
        return new double[] {320, 50};
    }
  }

  private static double screenWidthDp(@NonNull Context context) {
    return context.getResources().getConfiguration().screenWidthDp;
  }

  private static double screenHeightDp(@NonNull Context context) {
    return context.getResources().getConfiguration().screenHeightDp;
  }

  /** The AdMob smart banner ladder: 32dp on short screens, 90dp on tablets. */
  private static double smartBannerHeightDp(@NonNull Context context) {
    double height = screenHeightDp(context);
    if (height <= 400) return 32;
    if (height <= 720) return 50;
    return 90;
  }

  /**
   * Anchored adaptive banners are 15% of the screen height, clamped to the
   * 50–90dp band the networks actually serve. Landscape gets the shorter slot.
   */
  private static double adaptiveBannerHeightDp(@NonNull Context context) {
    Configuration configuration = context.getResources().getConfiguration();
    double height = Math.round(configuration.screenHeightDp * 0.15);
    if (configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
      return Math.max(32, Math.min(height, 50));
    }
    return Math.max(50, Math.min(height, 90));
  }
}
