import { DatePipe } from '@angular/common';
import { Component, computed, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { GamesService } from '../core/games.service';
import { Tournament } from '../core/models';
import { Art } from './art';
import { StatusBadge } from './status-badge';

/** Carte d'un tournoi, avec la bannière de son jeu. Le contenu projeté (bouton) se place en bas. */
@Component({
  selector: 'app-tournament-card',
  imports: [RouterLink, DatePipe, Art, StatusBadge],
  template: `
    <a class="card hover" [routerLink]="['/tournaments', t().id]" [style.--accent]="game()?.accent">
      <div class="top"><img [appArt]="game()?.bannerUrl" [slug]="game()?.slug" alt=""><app-status [status]="t().status" /></div>
      <div class="body">
        <span class="game">{{ game()?.name }}</span>
        <h3>{{ t().name }}</h3>
        <span class="muted small">{{ t().startDate ? (t().startDate | date: 'd MMMM y, HH:mm') : 'Date à définir' }}</span>
        <div class="places"><b>{{ t().participantCount }}</b>{{ t().maxParticipants ? ' / ' + t().maxParticipants : '' }} joueurs</div>
        @if (t().maxParticipants; as max) { <div class="bar"><i [style.width.%]="t().participantCount / max * 100"></i></div> }
        <ng-content />
      </div>
    </a>
  `,
  styles: [`
    :host { display: block; } .card { --accent: var(--violet); padding: 0; overflow: hidden; height: 100%; display: flex; flex-direction: column; }
    .card:hover { border-color: var(--accent); }
    .top { position: relative; height: 116px; flex: none; } .top img { width: 100%; height: 100%; object-fit: cover; display: block; }
    .top::after { content: ''; position: absolute; inset: 0; background: linear-gradient(180deg, rgba(8,10,20,.15), #10132a); }
    app-status { position: absolute; top: 12px; left: 12px; z-index: 1; background: rgba(8,10,20,.82); border-radius: 99px; }
    .body { padding: 6px 18px 18px; display: flex; flex-direction: column; gap: 5px; flex: 1; align-items: flex-start; }
    .game { font-size: 12px; font-weight: 700; letter-spacing: .6px; text-transform: uppercase; color: color-mix(in srgb, var(--accent) 70%, white); }
    h3 { font-size: 21px; line-height: 1.15; } .places { margin-top: auto; padding-top: 10px; color: var(--muted); font-size: 13px; } .places b { color: var(--text); }
    .bar { align-self: stretch; margin-bottom: 6px; } .bar > i { background: var(--accent); }
  `],
})
export class TournamentCard {
  readonly t = input.required<Tournament>();
  private readonly games = inject(GamesService);
  readonly game = computed(() => this.games.get(this.t().gameId));
}
