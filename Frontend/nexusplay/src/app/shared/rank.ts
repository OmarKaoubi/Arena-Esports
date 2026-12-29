import { Component, computed, input } from '@angular/core';

const RANKS = [
  { from: 1250, name: 'Diamant', color: '#67e8f9' },
  { from: 1150, name: 'Platine', color: '#5eead4' },
  { from: 1050, name: 'Or', color: '#ffd54a' },
  { from: 950, name: 'Argent', color: '#cbd5e1' },
  { from: 0, name: 'Bronze', color: '#e8a36e' },
];

/** Palier lu sur l'ELO (un joueur commence à 1000). Affichage seulement : aucune règle n'en dépend. */
export function rankOf(elo: number) { return RANKS.find(r => elo >= r.from) ?? RANKS[RANKS.length - 1]; }

@Component({
  selector: 'app-rank',
  template: `<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 2 4 5v6c0 5.2 3.4 9.6 8 11 4.6-1.4 8-5.8 8-11V5z"/><path class="in" d="m12 7 1.5 3 3.3.5-2.4 2.3.6 3.3-3-1.6-3 1.6.6-3.3-2.4-2.3 3.3-.5z"/></svg>{{ rank().name }}`,
  host: { '[style.color]': 'rank().color' },
  styles: [`:host { display: inline-flex; align-items: center; gap: 5px; font-weight: 700; font-size: 13px; } svg { width: 18px; height: 18px; fill: currentColor; } .in { fill: #0d1020; }`],
})
export class Rank {
  readonly elo = input.required<number>();
  readonly rank = computed(() => rankOf(this.elo()));
}
