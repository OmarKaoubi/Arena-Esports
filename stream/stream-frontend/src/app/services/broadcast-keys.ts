import { Injectable } from '@angular/core';
import { BroadcastInfo } from '../models/api.models';

/**
 * Publishing keys the server has just handed out. They stay in this tab's memory only, never in browser storage:
 * after a reload the key is gone and the creator generates a new one.
 */
@Injectable({ providedIn: 'root' })
export class BroadcastKeys {
  private readonly keys = new Map<string, string>();

  remember(info: BroadcastInfo): void {
    if (info.streamKey) this.keys.set(info.streamId, info.streamKey);
  }

  get(streamId: string): string | null {
    return this.keys.get(streamId) ?? null;
  }
}
