import * as React from 'react';

import { AudioRouterViewProps } from './AudioRouter.types';

export default function AudioRouterView(props: AudioRouterViewProps) {
  return (
    <div>
      <iframe
        style={{ flex: 1 }}
        src={props.url}
        onLoad={() => props.onLoad({ nativeEvent: { url: props.url } })}
      />
    </div>
  );
}
