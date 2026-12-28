import { ChatDeleted, ChatMessage } from '../models/api.models';

/** Merges history pages and live events by id, and never brings back a deleted message. */
export class ChatLog {
  private readonly deleted = new Set<number>();
  private messages: ChatMessage[] = [];

  apply(events: (ChatMessage | ChatDeleted)[]): ChatMessage[] {
    const byId = new Map(this.messages.map((m) => [m.id, m]));
    for (const event of events) {
      if ('deleted' in event) this.deleted.add(event.id);
      else byId.set(event.id, event);
    }
    this.deleted.forEach((id) => byId.delete(id));
    this.messages = [...byId.values()].sort((a, b) => a.id - b.id);
    return this.messages;
  }
}
