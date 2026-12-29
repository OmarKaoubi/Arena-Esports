import { Component, computed, input, signal } from '@angular/core';
import { API_URL, PLATFORM } from './config';
import { StoreItem } from './models';

/** Photo d'un objet, ou un cadre vide tant que l'admin n'en a pas ajouté. */
@Component({
  selector: 'app-picture',
  template: `
    @if (src(); as url) {
      <img [src]="url" [class.art]="art()" [alt]="item().name" loading="lazy" (error)="failed.set(url)">
    } @else {
      <span class="none">
        <svg viewBox="0 0 24 24" width="34" height="34" fill="none" stroke="currentColor" stroke-width="1.5" aria-hidden="true"><rect x="3" y="4" width="18" height="16" rx="2"/><circle cx="9" cy="10" r="2"/><path d="m4 18 5-5 4 4 3-3 4 4"/></svg>
        Pas encore de photo
      </span>
    }
  `,
  styles: `
    :host { display: block; aspect-ratio: 4 / 3; border-radius: 10px; overflow: hidden; background: var(--panel-2); }
    img { display: block; width: 100%; height: 100%; object-fit: cover; }
    img.art { object-fit: contain; padding: 8px; }
    .none { height: 100%; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 6px; color: var(--muted); font-size: 13px; text-align: center; }
  `,
})
export class Picture {
  item = input.required<Pick<StoreItem, 'name' | 'imageUrl'>>();
  /** Le visuel d'un jeu vient de NexusPlay ; une photo envoyée par l'admin vient de la boutique. */
  art = computed(() => !!this.item().imageUrl?.startsWith('/games/'));
  failed = signal('');
  src = computed(() => {
    const url = this.item().imageUrl;
    const full = !url ? null : !this.art() ? API_URL + url : PLATFORM ? PLATFORM.tournaments + url : null;
    return full === this.failed() ? null : full;
  });
}

const MAX_SIDE = 1000;

/** Réduit la photo choisie avant l'envoi : une photo de téléphone (plusieurs Mo) devient un fichier de quelques dizaines de Ko. */
export async function shrink(file: File): Promise<Blob> {
  if (!['image/png', 'image/jpeg', 'image/webp'].includes(file.type)) throw new Error('Choisis une photo PNG, JPEG ou WebP');
  const image = await createImageBitmap(file).catch(() => { throw new Error('Cette photo est illisible'); });
  const ratio = Math.min(1, MAX_SIDE / Math.max(image.width, image.height));
  const canvas = document.createElement('canvas');
  canvas.width = Math.max(1, Math.round(image.width * ratio));
  canvas.height = Math.max(1, Math.round(image.height * ratio));
  const context = canvas.getContext('2d')!;
  context.drawImage(image, 0, 0, canvas.width, canvas.height);
  image.close();
  const export_ = (type: string) => new Promise<Blob | null>(done => canvas.toBlob(done, type, 0.86));
  const webp = await export_('image/webp');
  if (webp?.type === 'image/webp') return webp;
  // navigateur sans WebP : JPEG, avec un fond à la place de la transparence
  context.globalCompositeOperation = 'destination-over';
  context.fillStyle = '#1b1d36';
  context.fillRect(0, 0, canvas.width, canvas.height);
  const jpeg = await export_('image/jpeg');
  if (!jpeg) throw new Error('Cette photo est illisible');
  return jpeg;
}
