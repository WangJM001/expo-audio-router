import { registerWebModule, NativeModule } from 'expo';

import { AudioRouterModuleEvents } from './AudioRouter.types';

class AudioRouterModule extends NativeModule<AudioRouterModuleEvents> {
  PI = Math.PI;
  async setValueAsync(value: string): Promise<void> {
    this.emit('onChange', { value });
  }
  hello() {
    return 'Hello world! 👋';
  }
}

export default registerWebModule(AudioRouterModule, 'AudioRouterModule');
