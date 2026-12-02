import type * as React from 'react';
import type { ColorValue, HostComponent, ViewProps } from 'react-native';
import codegenNativeComponent from 'react-native/Libraries/Utilities/codegenNativeComponent';
import codegenNativeCommands from 'react-native/Libraries/Utilities/codegenNativeCommands';
import type {
  DirectEventHandler,
  Double,
  WithDefault,
} from 'react-native/Libraries/Types/CodegenTypes';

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
  placement?: string;
  customData?: string;
  /** Background painted behind the native ad template. */
  adBackgroundColor?: ColorValue;
  /** Request an ad as soon as the view has a size and the SDK is initialized. */
  autoLoad?: WithDefault<boolean, true>;

  onAdLoaded?: DirectEventHandler<LoadedEvent>;
  onAdFailedToLoad?: DirectEventHandler<ErrorEvent>;
  /** Requires MAS >= 4.18.2; earlier SDKs do not report native ad clicks. */
  onAdClicked?: DirectEventHandler<PlacementEvent>;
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
  'Yodo1MasNativeView'
) as ComponentType;
