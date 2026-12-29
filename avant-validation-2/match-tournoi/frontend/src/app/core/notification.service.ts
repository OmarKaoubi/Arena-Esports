import { Injectable, inject, signal } from '@angular/core';
import { ApiService } from './api.service';
import { AppNotification } from './models';
import { ToastService } from './toast.service';

/** Notifications de l'utilisateur connecté (ex. « le tournoi X va commencer »), rafraîchies régulièrement. */
@Injectable({ providedIn: 'root' })
export class NotificationService {
  private readonly api = inject(ApiService);
  private readonly toast = inject(ToastService);

  readonly items = signal<AppNotification[]>([]);
  readonly unread = signal(0);
  private timer: ReturnType<typeof setInterval> | null = null;
  private seen = new Set<number>();
  private first = true;

  start() {
    if (this.timer) return;
    this.refresh();
    this.timer = setInterval(() => this.refresh(), 30_000);
  }

  stop() {
    if (this.timer) clearInterval(this.timer);
    this.timer = null;
    this.items.set([]);
    this.unread.set(0);
    this.seen = new Set();
    this.first = true;
  }

  refresh() {
    this.api.notifications().subscribe({
      next: p => {
        // une alerte apparue depuis le dernier passage : petit message à l'écran (pas à la première lecture)
        if (!this.first) p.items.filter(n => !n.read && !this.seen.has(n.id)).forEach(n => this.toast.ok(n.title));
        p.items.forEach(n => this.seen.add(n.id));
        this.first = false;
        this.items.set(p.items);
        this.unread.set(p.unread);
      },
      error: () => { /* silencieux : la cloche se met simplement à jour au prochain passage */ },
    });
  }

  /** {@code then} : à faire une fois la lecture enregistrée (quitter le site avant annulerait la requête). */
  read(n: AppNotification, then: () => void = () => undefined) {
    if (n.read) return then();
    this.items.update(l => l.map(x => (x.id === n.id ? { ...x, read: true } : x)));
    this.unread.update(c => Math.max(0, c - 1));
    this.api.markNotificationRead(n.id).subscribe({ next: then, error: () => { this.refresh(); then(); } });
  }

  readAll() {
    this.items.update(l => l.map(x => ({ ...x, read: true })));
    this.unread.set(0);
    this.api.markAllNotificationsRead().subscribe({ error: () => this.refresh() });
  }
}
