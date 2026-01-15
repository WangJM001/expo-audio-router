import { NativeModule, requireNativeModule } from 'expo';

import { AudioRouterModuleEvents } from './AudioRouter.types';

declare class AudioRouterModule extends NativeModule<AudioRouterModuleEvents> {
  PI: number;
  hello(): string;
  setValueAsync(value: string): Promise<void>;
}

// This call loads the native module object from the JSI.
export default requireNativeModule<AudioRouterModule>('AudioRouter');
