import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { avatarUrl } from '../shared/avatar';
import { config } from './config';

/**
 * Avatars des joueurs. Par défaut : une image de la galerie tirée de l'identifiant (voir shared/avatar.ts).
 * Un joueur peut choisir une autre image de la galerie ou téléverser la sienne : ces choix sont publics
 * (GET /api/players/avatars) et rafraîchis ici dès qu'ils changent.
 */
@Injectable({ providedIn: 'root' })
export class AvatarService {
  private readonly http = inject(HttpClient);
  private readonly base = config.apiUrl;

  /** idJoueur -> "av-NN" (galerie) ou "custom:<horodatage>" (image téléversée) ; absent = avatar par défaut. */
  readonly overrides = signal<Record<string, string>>({});

  load() {
    return this.http.get<Record<string, string>>(`${this.base}/players/avatars`).pipe(tap(o => this.overrides.set(o)));
  }

  url(id: string, name?: string): string {
    const o = this.overrides()[id];
    if (o?.startsWith('custom:')) return `${this.base}/players/${id}/avatar?v=${o.slice(7)}`;
    if (o) return `/avatars/${o}.svg`;
    return avatarUrl(id, name);
  }

  choose(me: string, key: string): Observable<{ avatar: string | null }> {
    return this.http.put<{ avatar: string | null }>(`${this.base}/me/avatar`, { preset: key }).pipe(tap(r => this.set(me, r.avatar)));
  }

  upload(me: string, image: Blob): Observable<{ avatar: string | null }> {
    const form = new FormData();
    form.append('file', image, 'avatar');
    return this.http.post<{ avatar: string | null }>(`${this.base}/me/avatar`, form).pipe(tap(r => this.set(me, r.avatar)));
  }

  reset(me: string): Observable<{ avatar: string | null }> {
    return this.http.delete<{ avatar: string | null }>(`${this.base}/me/avatar`).pipe(tap(() => this.set(me, null)));
  }

  private set(id: string, avatar: string | null) {
    this.overrides.update(o => {
      const next = { ...o };
      if (avatar) next[id] = avatar; else delete next[id];
      return next;
    });
  }
}

/** Recadre en carré et réduit à 256 px : l'image envoyée reste légère (le serveur refuse plus de 300 Ko). */
export async function toAvatarBlob(file: File, size = 256): Promise<Blob> {
  if (!file.type.startsWith('image/')) throw new Error('Choisis un fichier image (PNG, JPEG ou WebP)');
  const bmp = await createImageBitmap(file);
  const canvas = document.createElement('canvas');
  canvas.width = canvas.height = size;
  const side = Math.min(bmp.width, bmp.height);
  canvas.getContext('2d')!.drawImage(bmp, (bmp.width - side) / 2, (bmp.height - side) / 2, side, side, 0, 0, size, size);
  bmp.close();
  const blob = await new Promise<Blob | null>(res => canvas.toBlob(res, 'image/webp', 0.9));
  if (!blob) throw new Error("Impossible de préparer l'image");
  return blob;
}
