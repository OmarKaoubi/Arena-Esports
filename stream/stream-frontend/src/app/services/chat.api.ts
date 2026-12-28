import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { environment } from '../../environments/environment';
import { ChatPage } from '../models/api.models';

@Injectable({ providedIn: 'root' })
export class ChatApi {
  private readonly http = inject(HttpClient);

  history(streamId: string, before?: number, size = 50) {
    const params: Record<string, number> = before ? { before, size } : { size };
    return this.http.get<ChatPage>(`${environment.apiUrl}/streams/${streamId}/messages`, { params });
  }
  delete(messageId: number) {
    return this.http.delete<void>(`${environment.apiUrl}/admin/messages/${messageId}`);
  }
}
