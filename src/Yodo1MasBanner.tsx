import {
  forwardRef,
  useCallback,
  useImperativeHandle,
  useMemo,
  useRef,
  useState,
} from 'react';
import type { ComponentRef } from 'react';
import { StyleSheet } from 'react-native';
import type { StyleProp, ViewProps, ViewStyle } from 'react-native';
import NativeBannerView, {
  Commands,
} from './specs/Yodo1MasBannerViewNativeComponent';
import type {
  BannerAdSize,
  BannerSize,
  Yodo1MasAdError,
  Yodo1MasAdValue,
} from './types';

/**
 * Sizes MAS reports for the fixed banner formats. Used only to reserve space
 * on the very first frame — the native view reports its real size through
 * `onAdSizeChange` and that value always wins.
 */
const INTRINSIC_SIZE: Partial<Record<BannerAdSize, BannerSize>> = {
  banner: { width: 320, height: 50 },
  largeBanner: { width: 320, height: 100 },
  mediumRectangle: { width: 300, height: 250 },
};

/** Fluid formats stretch to the container and only pin their height. */
const FLUID_FALLBACK_HEIGHT = 50;

export interface Yodo1MasBannerProps extends Omit<ViewProps, 'children'> {
  /** Defaults to `banner` (320x50). */
  size?: BannerAdSize;
  /** MAS placement name, as configured in the Yodo1 dashboard. */
  placement?: string;
  /** Arbitrary string forwarded to the mediated networks. */
  customData?: string;
  /**
   * Request an ad as soon as the view is mounted and the SDK is initialized.
   * Set to `false` to drive loading yourself through the ref.
   */
  autoLoad?: boolean;
  /**
   * Collapse the view to zero height until an ad is actually on screen, so an
   * unfilled banner leaves no gap in the layout. Defaults to `false`, which
   * keeps the slot reserved and avoids content shifting when the ad arrives.
   */
  hideUntilLoaded?: boolean;
  style?: StyleProp<ViewStyle>;

  onAdLoaded?: (event: BannerSize & { placement: string }) => void;
  onAdFailedToLoad?: (error: Yodo1MasAdError & { placement: string }) => void;
  onAdOpened?: (event: { placement: string }) => void;
  onAdFailedToOpen?: (error: Yodo1MasAdError & { placement: string }) => void;
  onAdClosed?: (event: { placement: string }) => void;
  onAdRevenuePaid?: (value: Yodo1MasAdValue & { placement: string }) => void;
  /**
   * Fires whenever the space the banner occupies changes — on mount with the
   * expected size, and again once the network fills it with its real size.
   */
  onSizeChange?: (size: BannerSize) => void;
}

export interface Yodo1MasBannerHandle {
  /** Requests a new ad. Use with `autoLoad={false}` or to force a refresh. */
  loadAd(): void;
  /** Releases the underlying ad view. The component reloads if re-shown. */
  destroyAd(): void;
}

/**
 * A banner rendered as a real React Native view: it participates in flexbox
 * layout, scrolls inside a `ScrollView`, can be animated, and can be placed
 * anywhere in the tree — there is no fixed top/bottom overlay involved.
 *
 * The view reserves the correct amount of space before the ad arrives and
 * reconciles to the network's real size once it does, so the surrounding
 * layout does not jump.
 */
export const Yodo1MasBanner = forwardRef<
  Yodo1MasBannerHandle,
  Yodo1MasBannerProps
>(function Yodo1MasBanner(
  {
    size = 'banner',
    placement,
    customData,
    autoLoad = true,
    hideUntilLoaded = false,
    style,
    onAdLoaded,
    onAdFailedToLoad,
    onAdOpened,
    onAdFailedToOpen,
    onAdClosed,
    onAdRevenuePaid,
    onSizeChange,
    ...viewProps
  },
  ref
) {
  const nativeRef = useRef<ComponentRef<typeof NativeBannerView>>(null);
  const isFluid = size === 'adaptiveBanner' || size === 'smartBanner';

  const [measured, setMeasured] = useState<BannerSize | null>(null);
  const [filled, setFilled] = useState(false);

  useImperativeHandle(
    ref,
    () => ({
      loadAd: () => {
        if (nativeRef.current) Commands.loadAd(nativeRef.current);
      },
      destroyAd: () => {
        if (nativeRef.current) Commands.destroyAd(nativeRef.current);
      },
    }),
    []
  );

  const handleSizeChange = useCallback(
    (event: { nativeEvent: BannerSize }) => {
      const next = event.nativeEvent;
      setMeasured((current) =>
        current && current.width === next.width && current.height === next.height
          ? current
          : next
      );
      onSizeChange?.(next);
    },
    [onSizeChange]
  );

  const handleLoaded = useCallback(
    (event: { nativeEvent: BannerSize & { placement: string } }) => {
      setFilled(true);
      onAdLoaded?.(event.nativeEvent);
    },
    [onAdLoaded]
  );

  const handleFailedToLoad = useCallback(
    (event: { nativeEvent: Yodo1MasAdError & { placement: string } }) => {
      // `filled` is deliberately left alone: MAS refreshes banners on a timer,
      // and collapsing the slot on a failed *refresh* would shift the layout
      // out from under a banner the user is already looking at.
      onAdFailedToLoad?.(event.nativeEvent);
    },
    [onAdFailedToLoad]
  );

  const sizeStyle = useMemo<ViewStyle>(() => {
    const collapsed = hideUntilLoaded && !filled;
    if (collapsed) return { width: 0, height: 0 };

    const intrinsic = INTRINSIC_SIZE[size];
    const height =
      measured?.height ?? intrinsic?.height ?? FLUID_FALLBACK_HEIGHT;

    // Fluid formats take whatever width the parent gives them, so the native
    // side can compute the adaptive height against the real container width.
    if (isFluid) return { alignSelf: 'stretch', height };
    return { width: measured?.width ?? intrinsic?.width ?? 320, height };
  }, [filled, hideUntilLoaded, isFluid, measured, size]);

  return (
    <NativeBannerView
      {...viewProps}
      ref={nativeRef}
      style={StyleSheet.flatten([sizeStyle, style])}
      size={size}
      placement={placement}
      customData={customData}
      autoLoad={autoLoad}
      onAdSizeChange={handleSizeChange}
      onAdLoaded={handleLoaded}
      onAdFailedToLoad={handleFailedToLoad}
      onAdOpened={
        onAdOpened && ((e: { nativeEvent: { placement: string } }) =>
          onAdOpened(e.nativeEvent))
      }
      onAdFailedToOpen={
        onAdFailedToOpen &&
        ((e: { nativeEvent: Yodo1MasAdError & { placement: string } }) =>
          onAdFailedToOpen(e.nativeEvent))
      }
      onAdClosed={
        onAdClosed && ((e: { nativeEvent: { placement: string } }) =>
          onAdClosed(e.nativeEvent))
      }
      onAdRevenuePaid={
        onAdRevenuePaid &&
        ((e: { nativeEvent: Yodo1MasAdValue & { placement: string } }) =>
          onAdRevenuePaid(e.nativeEvent))
      }
    />
  );
});
