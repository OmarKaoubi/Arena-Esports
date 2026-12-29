import { Injectable, inject, signal } from '@angular/core';
import { Client } from '@stomp/stompjs';
import { environment } from '../../environments/environment';
import { AuthService } from '../core/auth.service';
import { ChatDeleted, ChatMessage, StatusChanged, ViewerCount } from '../models/api.models';

export interface RoomHandlers {
  chat?: (event: ChatMessage | ChatDeleted) => void;
  viewers?: (event: ViewerCount) => void;
  status?: (event: StatusChanged) => void;
  error?: (message: string) => void;
  /** Runs after every (re)connection, so the caller can reload what it may have missed. */
  connected?: () => void;
}

export interface Room {
  readonly online: ReturnType<typeof signal<boolean>>;
  send(content: string): boolean;
  close(): void;
}

/** One STOMP connection per watched stream. The JWT travels in the CONNECT frame. */
@Injectable({ providedIn: 'root' })
export class RealtimeService {
  private readonly auth = inject(AuthService);

  open(streamId: string, handlers: RoomHandlers): Room {
    const online = signal(false);
    const client = new Client({
      brokerURL: environment.wsUrl,
      reconnectDelay: 3000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      beforeConnect: async () => {
        const token = await this.auth.token();
        client.connectHeaders = token ? { Authorization: `Bearer ${token}` } : {};
      },
      onConnect: () => {
        online.set(true);
        const topic = `/topic/streams/${streamId}`;
        client.subscribe(`${topic}/chat`, (m) => handlers.chat?.(JSON.parse(m.body)));
        client.subscribe(`${topic}/viewers`, (m) => handlers.viewers?.(JSON.parse(m.body)));
        client.subscribe(`${topic}/status`, (m) => handlers.status?.(JSON.parse(m.body)));
        client.subscribe('/user/queue/errors', (m) => handlers.error?.(JSON.parse(m.body).message));
        handlers.connected?.();
      },
      onStompError: (frame) => console.warn('STOMP error', frame.headers['message']),
      onWebSocketClose: () => online.set(false),
    });
    client.activate();
    return {
      online,
      send: (content) => {
        if (!client.connected) return false;
        client.publish({ destination: `/app/streams/${streamId}/chat`, body: JSON.stringify({ content }) });
        return true;
      },
      close: () => void client.deactivate(),
    };
  }
}
