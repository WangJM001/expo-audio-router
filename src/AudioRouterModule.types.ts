export interface AudioDevice {
  type: 'BLUETOOTH' | 'HEADPHONES' | 'SPEAKER' | 'EARPIECE';
  selected: boolean;
}

export type AudioRouterEvents = {
  AudioRouterDeviceChange: (event: { devices: AudioDevice[] }) => void;
};
