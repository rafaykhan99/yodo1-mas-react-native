import type * as React from 'react';
import type { HostComponent, ViewProps } from 'react-native';
import codegenNativeComponent from 'react-native/Libraries/Utilities/codegenNativeComponent';
import codegenNativeCommands from 'react-native/Libraries/Utilities/codegenNativeCommands';
import type {
  DirectEventHandler,
  Double,
  WithDefault,
} from 'react-native/Libraries/Types/CodegenTypes';

type SizeEvent = Readonly<{
  width: Double;
  height: Double;
}>;

type LoadedEvent = Readonly<{
  width: Double;
  height: Double;
  placement: string;
}>;

type ErrorEvent = Readonly<{
  code: Double;
  message: string;
  placement: string;
}>;

type PlacementEvent = Readonly<{
  placement: string;
}>;

type RevenueEvent = Readonly<{
  revenue: Double;
  currency: string;
  precision: string;
  network: string;
  placement: string;
}>;

export interface NativeProps extends ViewProps {
  /** 'banner' | 'largeBanner' | 'mediumRectangle' | 'smartBanner' | 'adaptiveBanner' */
  size?: WithDefault<string, 'banner'>;
  placement?: string;
  customData?: string;
  /** Request an ad as soon as the view mounts and the SDK is initialized. */
  autoLoad?: WithDefault<boolean, true>;

  onAdSizeChange?: DirectEventHandler<SizeEvent>;
  onAdLoaded?: DirectEventHandler<LoadedEvent>;
  onAdFailedToLoad?: DirectEventHandler<ErrorEvent>;
  onAdOpened?: DirectEventHandler<PlacementEvent>;
  onAdFailedToOpen?: DirectEventHandler<ErrorEvent>;
  onAdClosed?: DirectEventHandler<PlacementEvent>;
  onAdRevenuePaid?: DirectEventHandler<RevenueEvent>;
}

type ComponentType = HostComponent<NativeProps>;

export interface NativeCommands {
  loadAd: (viewRef: React.ElementRef<ComponentType>) => void;
  destroyAd: (viewRef: React.ElementRef<ComponentType>) => void;
}

export const Commands: NativeCommands = codegenNativeCommands<NativeCommands>({
  supportedCommands: ['loadAd', 'destroyAd'],
});

export default codegenNativeComponent<NativeProps>(
  'Yodo1MasBannerView'
) as ComponentType;
