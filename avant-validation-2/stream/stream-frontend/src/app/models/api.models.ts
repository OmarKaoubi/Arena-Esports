/** Mirrors the Java records in stream-service/src/main/java/com/gaming/stream/dto. */
/** NATIVE streams are broadcast from OBS to our own media server. */
export type Platform = 'TWITCH' | 'YOUTUBE_LIVE' | 'NATIVE';
export type MediaState = 'WAITING' | 'ONLINE' | 'INTERRUPTED' | 'OFFLINE';
export type StreamStatus = 'CREATED' | 'LIVE' | 'ENDED';

export interface StreamSummary {
  id: string;
  streamerId: string;
  streamerName: string;
  title: string;
  gameCode: string;
  gameName: string;
  platform: Platform;
  thumbnailUrl: string | null;
  status: StreamStatus;
  startedAt: string | null;
  endedAt: string | null;
  durationSeconds: number | null;
  viewerCount: number;
}

export interface StreamResponse extends StreamSummary {
  description: string | null;
  /** External streams only. */
  streamUrl: string | null;
  embedUrl: string | null;
  /** Native streams only. */
  playback: PlaybackInfo | null;
}

export interface PlaybackInfo {
  webrtcUrl: string;
  hlsUrl: string;
  mediaState: MediaState;
  recordingEnabled: boolean;
}

/** OBS settings, returned to the owner of a native stream only. */
export interface BroadcastInfo {
  streamId: string;
  status: StreamStatus;
  mediaState: MediaState;
  serverUrl: string;
  streamPath: string;
  /** Present only right after a key was generated: the server does not keep it. */
  streamKey: string | null;
  keyCreatedAt: string | null;
  recordingEnabled: boolean;
  interruptedAt: string | null;
  reconnectGraceSeconds: number;
  instructions: string[];
}

export interface StreamCreated extends StreamResponse {
  broadcast?: BroadcastInfo;
}

export interface StreamRequest {
  title: string;
  description: string | null;
  gameCode: string;
  gameName: string;
  platform: Platform;
  streamUrl: string | null;
  recordingEnabled?: boolean;
}

export interface PageResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface ReplayRequest {
  title: string;
  replayUrl: string;
  platform: Platform;
  thumbnailUrl: string | null;
  durationSeconds: number;
}

export interface ReplayResponse extends ReplayRequest {
  id: string;
  streamId: string;
  createdAt: string;
}

export interface ViewerCount { streamId: string; count: number; }
export interface ChatMessage { id: number; senderName: string; content: string; sentAt: string; }
export interface ChatDeleted { id: number; deleted: true; }
export interface ChatPage { items: ChatMessage[]; nextBefore: number | null; }
export interface StatusChanged { streamId: string; status: StreamStatus; mediaState?: MediaState; }

export const PLATFORM_LABEL: Record<Platform, string> = { TWITCH: 'Twitch', YOUTUBE_LIVE: 'YouTube Live', NATIVE: 'Arena Live' };
