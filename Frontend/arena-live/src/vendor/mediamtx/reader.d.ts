/** Importing "reader.js" defines window.MediaMTXWebRTCReader. */
export {};

declare global {
  interface MediaMTXReaderConfig {
    url: string;
    onError?: (error: string) => void;
    onTrack?: (event: RTCTrackEvent) => void;
  }
  interface Window {
    MediaMTXWebRTCReader: new (config: MediaMTXReaderConfig) => { close(): void };
  }
}
