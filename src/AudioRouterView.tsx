import { requireNativeView } from 'expo';
import * as React from 'react';

import { AudioRouterViewProps } from './AudioRouter.types';

const NativeView: React.ComponentType<AudioRouterViewProps> =
  requireNativeView('AudioRouter');

export default function AudioRouterView(props: AudioRouterViewProps) {
  return <NativeView {...props} />;
}
