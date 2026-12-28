import { Injectable, signal } from '@angular/core';

export interface Toast { id: number; kind: 'success' | 'error'; text: string; }

@Injectable({ providedIn: 'root' })
export class ToastService {
  private nextId = 1;
  readonly toasts = signal<Toast[]>([]);

  success(text: string): void { this.add('success', text); }
  error(text: string): void { this.add('error', text); }

  dismiss(id: number): void {
    this.toasts.update((list) => list.filter((t) => t.id !== id));
  }

  private add(kind: Toast['kind'], text: string): void {
    const id = this.nextId++;
    this.toasts.update((list) => [...list.filter((t) => t.text !== text), { id, kind, text }].slice(-4));
    setTimeout(() => this.dismiss(id), kind === 'error' ? 7000 : 4000);
  }
}
