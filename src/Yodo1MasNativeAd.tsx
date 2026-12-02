import { forwardRef, useImperativeHandle, useMemo, useRef } from 'react';
import type { ComponentRef } from 'react';
import { StyleSheet } from 'react-native';
import type {
  ColorValue,
  StyleProp,
  ViewProps,
  ViewStyle,
} from 'react-native';
import NativeAdView, {
  Commands,
} from './specs/Yodo1MasNativeViewNativeComponent';
import type { BannerSize, Yodo1MasAdError, Yodo1MasAdValue } from './types';

/**
 * Height used when the caller's style does not set one. It matches the
 * container the MAS docs use for their own samples, and leaves room for the
 * medium template's media view.
 */
export const DEFAULT_NATIVE_AD_HEIGHT = 300;

export interface Yodo1MasNativeAdProps extends Omit<ViewProps, 'children'> {
  /** MAS placement name, as configured in the Yodo1 dashboard. */
  placement?: string;
  /** Arbitrary string forwarded to the mediated networks. Max 8KB. */
  customData?: string;
  /** Colour painted behind the ad template. */
  adBackgroundColor?: ColorValue;
  /**
   * Request an ad as soon as the view has been laid out and the SDK is
   * initialized. Set to `false` to drive loading yourself through the ref.
   */
  autoLoad?: boolean;
  /**
   * The ad fills whatever box this style gives it. Width defaults to the
   * parent's width and height to {@link DEFAULT_NATIVE_AD_HEIGHT}; the mediated
   * network lays its template out to fit.
   */
  style?: StyleProp<ViewStyle>;

  /** `width`/`height` are the slot size the ad was requested for. */
  onAdLoaded?: (event: BannerSize & { placement: string }) => void;
  onAdFailedToLoad?: (error: Yodo1MasAdError & { placement: string }) => void;
  /**
   * Requires MAS 4.18.2 or later; earlier SDKs do not report native ad
   * clicks.
   */
  onAdClicked?: (event: { placement: string }) => void;
  onAdRevenuePaid?: (value: Yodo1MasAdValue & { placement: string }) => void;
}

export interface Yodo1MasNativeAdHandle {
  /**
   * Requests a fresh ad, replacing the current one. Use with
   * `autoLoad={false}` or to refresh the slot.
   */
  loadAd(): void;
  /** Releases the underlying ad view. */
  destroyAd(): void;
}

/**
 * A MAS native ad rendered as a real React Native view.
 *
 * MAS native ads are template based: the mediated network draws its own
 * headline, icon, media and call-to-action inside the box you give it. Size
 * the component with `style` like any other view — the template (small or
 * medium, chosen in the Yodo1 dashboard) adapts to that box.
 *
 * The size is read when the ad is requested, so resizing the slot afterwards
 * stretches the existing creative rather than re-laying it out; call
 * `loadAd()` through the ref if the slot changes size substantially.
 */
export const Yodo1MasNativeAd = forwardRef<
  Yodo1MasNativeAdHandle,
  Yodo1MasNativeAdProps
>(function Yodo1MasNativeAd(
  {
    placement,
    customData,
    adBackgroundColor,
    autoLoad = true,
    style,
    onAdLoaded,
    onAdFailedToLoad,
    onAdClicked,
    onAdRevenuePaid,
    ...viewProps
  },
  ref
) {
  const nativeRef = useRef<ComponentRef<typeof NativeAdView>>(null);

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

  const flatStyle = useMemo<ViewStyle>(
    () =>
      StyleSheet.flatten([
        { alignSelf: 'stretch', height: DEFAULT_NATIVE_AD_HEIGHT },
        style,
      ]),
    [style]
  );

  return (
    <NativeAdView
      {...viewProps}
      ref={nativeRef}
      style={flatStyle}
      placement={placement}
      customData={customData}
      adBackgroundColor={adBackgroundColor}
      autoLoad={autoLoad}
      onAdLoaded={
        onAdLoaded &&
        ((e: { nativeEvent: BannerSize & { placement: string } }) =>
          onAdLoaded(e.nativeEvent))
      }
      onAdFailedToLoad={
        onAdFailedToLoad &&
        ((e: { nativeEvent: Yodo1MasAdError & { placement: string } }) =>
          onAdFailedToLoad(e.nativeEvent))
      }
      onAdClicked={
        onAdClicked &&
        ((e: { nativeEvent: { placement: string } }) =>
          onAdClicked(e.nativeEvent))
      }
      onAdRevenuePaid={
        onAdRevenuePaid &&
        ((e: { nativeEvent: Yodo1MasAdValue & { placement: string } }) =>
          onAdRevenuePaid(e.nativeEvent))
      }
    />
  );
});
