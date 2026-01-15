import { NativeModule, requireNativeModule } from 'expo';
import { AudioRouterEvents } from './AudioRouterModule.types';

/**
 * Audio mode constants matching Jitsi Meet's implementation.
 * - DEFAULT: Used before and after every call
 * - AUDIO_CALL: Audio only calls, uses earpiece by default
 * - VIDEO_CALL: Video calls and live streaming, uses speaker by default
 */
export enum AudioMode {
  DEFAULT = 0,
  AUDIO_CALL = 1,
  VIDEO_CALL = 2,
}

declare class AudioRouterModule extends NativeModule<AudioRouterEvents> {
  setMode(mode: AudioMode): Promise<void>;
}

// This call loads the native module object from the JSI.
export default requireNativeModule<AudioRouterModule>('AudioRouter');
