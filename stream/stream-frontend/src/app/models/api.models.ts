/** Mirrors the Java records in stream-service/src/main/java/com/gaming/stream/dto. */
export type Platform = 'TWITCH' | 'YOUTUBE_LIVE';
export type StreamStatus = 'CREATED' | 'LIVE' | 'ENDED';

export interface StreamSummary {
  id: string;
  streamerId: string;
  streamerName: string;
  title: string;
  gameCode: string;
  gameName: string;
  platform: Platform;
  thumbnailUrl: string;
  status: StreamStatus;
  startedAt: string | null;
  endedAt: string | null;
  durationSeconds: number | null;
  viewerCount: number;
}

export interface StreamResponse extends StreamSummary {
  description: string | null;
  streamUrl: string;
  embedUrl: string;
}

export interface StreamRequest {
  title: string;
  description: string | null;
  gameCode: string;
  gameName: string;
  platform: Platform;
  streamUrl: string;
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
export interface StatusChanged { streamId: string; status: StreamStatus; }

export const PLATFORM_LABEL: Record<Platform, string> = { TWITCH: 'Twitch', YOUTUBE_LIVE: 'YouTube Live' };
