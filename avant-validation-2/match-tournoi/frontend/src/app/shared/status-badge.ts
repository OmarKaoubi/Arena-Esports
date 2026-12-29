import { Component, input } from '@angular/core';

const LABELS: Record<string, string> = {
  DRAFT: 'Brouillon', OPEN: 'Ouvert', IN_PROGRESS: 'En cours', FINISHED: 'Terminé', CANCELLED: 'Annulé',
  SCHEDULED: 'Planifié', LIVE: 'En direct',
};

@Component({
  selector: 'app-status',
  template: `<span class="b" [class]="status()">{{ label() }}</span>`,
  styles: [`
    .b { white-space: nowrap; display: inline-flex; align-items: center; gap: 6px; padding: 3px 11px; border-radius: 99px; font-size: 11px; font-weight: 700;
         letter-spacing: .6px; text-transform: uppercase; border: 1px solid currentColor; background: color-mix(in srgb, currentColor 14%, transparent); }
    .DRAFT, .SCHEDULED { color: #9aa0c4; }
    .OPEN { color: #22d3ee; }
    .IN_PROGRESS, .LIVE { color: #ff3d71; }
    .FINISHED { color: #19e68c; }
    .CANCELLED { color: #ffb020; }
    .LIVE::before, .IN_PROGRESS::before { content: ''; width: 7px; height: 7px; border-radius: 50%; background: currentColor; animation: pulse 1.1s infinite; }
    @keyframes pulse { 50% { opacity: .25; transform: scale(.7); } }
  `],
})
export class StatusBadge {
  readonly status = input.required<string>();
  label() { return LABELS[this.status()] ?? this.status(); }
}
