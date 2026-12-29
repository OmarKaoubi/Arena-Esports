import { Component, signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { GamesService } from '../core/games.service';
import { AvatarService } from '../core/avatar.service';
import { avatarUrl } from '../shared/avatar';
import { Pagination } from '../shared/pagination';
import { Player } from '../shared/player';
import { StatusBadge } from '../shared/status-badge';
import { Art } from '../shared/art';
import { rankOf } from '../shared/rank';
import { blocks } from './article/article';
import { GameDetail } from './game-detail/game-detail';
import { Games } from './games/games';
import { Leaderboard } from './leaderboard/leaderboard';
import { TournamentDetail } from './tournament-detail/tournament-detail';

const text = (f: ComponentFixture<unknown>) => (f.nativeElement as HTMLElement).innerText;
function render<T>(type: new () => T, inputs: Record<string, unknown> = {}) {
  const f = TestBed.createComponent(type);
  Object.entries(inputs).forEach(([k, v]) => f.componentRef.setInput(k, v));
  f.detectChanges();
  return f;
}

const GAME = { id: 2, slug: 'valorant', name: 'VALORANT', publisher: 'Riot Games', developer: 'Riot Games', releaseYear: 2020, categories: ['FPS tactique'], teamFormat: '5 contre 5',
  tagline: 'T', description: 'D', logoUrl: null, coverUrl: null, bannerUrl: null, backgroundUrl: null, accent: '#ff4655', officialUrl: null, active: true, tournaments: 2 };
const catalogue = { all: signal([GAME, { ...GAME, id: 5, slug: 'fortnite', name: 'Fortnite', categories: ['Battle royale'] }]), active: () => [GAME], get: (id: number) => id === 2 ? GAME : undefined, name: () => 'VALORANT', reload: () => undefined };
const GAMES = { provide: GamesService, useValue: catalogue };

describe('Éléments communs', () => {
  it('pagination : 5 pages au plus, autour de la page courante', () => {
    const at = (page: number, totalPages: number) => render(Pagination, { page, totalPages }).componentInstance.pages();
    expect(at(0, 3)).toEqual([0, 1, 2]);
    expect(at(0, 20)).toEqual([0, 1, 2, 3, 4]);
    expect(at(10, 20)).toEqual([8, 9, 10, 11, 12]);
    expect(at(19, 20)).toEqual([15, 16, 17, 18, 19]);
  });

  it('pagination : masquée pour une seule page, précédent bloqué au début', () => {
    expect(text(render(Pagination, { page: 0, totalPages: 1 })).trim()).toBe('');
    const f = render(Pagination, { page: 0, totalPages: 2 });
    const go: number[] = [];
    f.componentInstance.go.subscribe(p => go.push(p));
    const buttons = (f.nativeElement as HTMLElement).querySelectorAll('button');
    expect(buttons[0].disabled).toBeTrue();
    buttons[buttons.length - 1].click();
    expect(go).toEqual([1]);
  });

  it('avatar : toujours le même pour un joueur, neutre pour un compte supprimé', () => {
    expect(avatarUrl('p-1')).toBe(avatarUrl('p-1'));
    expect(avatarUrl('p-1')).toMatch(/^\/avatars\/av-(0[1-9]|1\d|2[0-4])\.svg$/);
    expect(avatarUrl('p-1', 'Joueur supprimé')).toBe('/avatars/deleted.svg');
  });

  it('joueur : les initiales remplacent une image introuvable', () => {
    TestBed.configureTestingModule({
      providers: [provideRouter([]), { provide: AvatarService, useValue: { url: () => 'data:image/gif;base64,R0lGODlhAQABAAAAACw=' } }],
    });
    const f = render(Player, { id: 'p-1', name: 'Amine Ben Salah', label: false });
    expect(f.nativeElement.querySelector('img')).not.toBeNull();
    f.componentInstance.onError();
    f.detectChanges();
    expect(text(f).trim()).toBe('AS');
  });

  it('statut : en français', () => {
    expect(render(StatusBadge, { status: 'IN_PROGRESS' }).componentInstance.label()).toBe('En cours');
  });
});

describe('Classement', () => {
  it('podium, pourcentage de victoires, et message si personne n’est classé', () => {
    const api = jasmine.createSpyObj('ApiService', ['leaderboard']);
    TestBed.configureTestingModule({
      providers: [provideRouter([]), GAMES, { provide: ApiService, useValue: api }, { provide: AvatarService, useValue: { url: () => 'data:,' } }],
    });
    const rating = (i: number) => ({ playerId: 'p-' + i, playerName: 'Joueur ' + i, elo: 1100 - i, wins: 2, losses: 1, matchesPlayed: 3 });
    api.leaderboard.and.returnValue(of([1, 2, 3, 4].map(rating)));
    const f = render(Leaderboard);
    expect(f.componentInstance.podium().map(p => p.r.playerId)).toEqual(['p-1', 'p-2', 'p-3']);
    expect(f.nativeElement.querySelectorAll('tbody tr').length).toBe(4);
    expect(text(f)).toContain('67%');
    expect(f.componentInstance.winRate({ ...rating(1), wins: 0, matchesPlayed: 0 } as never)).toBe(0);

    api.leaderboard.and.returnValue(of([]));
    f.componentInstance.setGame(7);
    f.detectChanges();
    expect(api.leaderboard).toHaveBeenCalledWith(7, 50);
    expect(text(f)).toContain('Aucun joueur classé');
    api.leaderboard.and.returnValue(throwError(() => new Error('503')));
    f.componentInstance.setGame(5);
    f.detectChanges();
    expect(text(f)).toContain('Classement momentanément indisponible');
    expect(text(f)).not.toContain('Aucun joueur classé');
    api.leaderboard.and.returnValue(of([]));
    f.componentInstance.setGame(7);
    f.componentInstance.setGame(0);                        // identifiant de jeu invalide : ignoré
    expect(f.componentInstance.gameId()).toBe(7);
  });
});

describe('Page d’un tournoi', () => {
  let api: jasmine.SpyObj<ApiService>, id = 0;
  const match = (round: number, a: string, b: string, winner: string | null, status = winner ? 'FINISHED' : 'SCHEDULED') => ({
    id: ++id, round, status, firstPlayerId: a, secondPlayerId: b, firstPlayerName: a.toUpperCase(), secondPlayerName: b.toUpperCase(),
    winnerId: winner, firstPlayerScore: 2, secondPlayerScore: 0, gameId: 1, tournamentId: 1, scheduledAt: null,
  });

  beforeEach(() => {
    api = jasmine.createSpyObj('ApiService', ['tournament', 'matches', 'participants']);
    TestBed.configureTestingModule({
      providers: [provideRouter([]), GAMES, { provide: ApiService, useValue: api }, { provide: AvatarService, useValue: { url: () => 'data:,' } }],
    });
  });

  async function open(tournament: object, matches: object[] = []) {
    api.tournament.and.returnValue(of({ id: 1, name: 'Carthage Cup', gameId: 1, status: 'IN_PROGRESS', maxParticipants: 8, participantCount: 4, ...tournament }) as never);
    api.matches.and.returnValue(of({ content: matches }) as never);
    api.participants.and.returnValue(of([]));
    const f = render(TournamentDetail, { id: '1' });
    await f.whenStable();
    f.detectChanges();
    return f;
  }

  it('nomme les tours et propose le suivant quand tous les matchs sont joués', async () => {
    const semis = [match(1, 'a', 'b', 'a'), match(1, 'c', 'd', 'c')];
    let page = (await open({}, semis)).componentInstance;
    expect([page.roundName(1), page.nextRoundReady(), page.champion()]).toEqual(['Demi-finales', true, null]);
    page = (await open({}, [semis[0], match(1, 'c', 'd', null)])).componentInstance;
    expect(page.nextRoundReady()).toBeFalse();
  });

  it('affiche le champion une fois le tournoi terminé', async () => {
    const all = [match(1, 'a', 'b', 'a'), match(1, 'c', 'd', 'c'), match(2, 'a', 'c', 'c')];
    const f = await open({ status: 'FINISHED' }, all);
    expect(f.componentInstance.champion()).toEqual({ id: 'c', name: 'C' });
    expect(f.componentInstance.roundName(2)).toBe('Finale');
    expect((await open({ status: 'IN_PROGRESS' }, all)).componentInstance.champion()).toBeNull();
  });

  it('un match annulé puis recréé ne compte qu’une place', async () => {
    const page = (await open({}, [match(1, 'a', 'b', null, 'CANCELLED'), match(1, 'b', 'a', 'a'), match(1, 'c', 'd', 'c')])).componentInstance;
    expect([page.roundName(1), page.nextRoundReady()]).toEqual(['Demi-finales', true]);
  });

  it('le bracket demande 2, 4, 8… joueurs', async () => {
    for (const [count, possible] of [[0, false], [1, false], [2, true], [3, false], [4, true], [6, false], [8, true]] as const) {
      const page = (await open({ participantCount: count })).componentInstance;
      expect(page.bracketPossible()).withContext(`${count} joueurs`).toBe(possible);
      expect(page.isFull()).toBe(count === 8);
    }
  });

  it('un visiteur ne voit aucune action de gestion, un organisateur oui', async () => {
    const f = await open({ status: 'OPEN' });
    expect(text(f)).not.toContain('Annuler');
    TestBed.inject(AuthService).user.set({ id: 'o', username: 'o', name: 'O', email: '', roles: ['ORGANIZER'] });
    f.detectChanges();
    expect(text(f)).toContain('Annuler');
  });

  it('un tournoi inexistant est annoncé clairement', async () => {
    api.tournament.and.returnValue(throwError(() => ({ status: 404 })));
    api.matches.and.returnValue(of({ content: [] }) as never);
    api.participants.and.returnValue(of([]));
    const f = render(TournamentDetail, { id: '999' });
    await f.whenStable();
    f.detectChanges();
    expect(text(f)).toContain("n'existe pas ou a été supprimé");
  });
});

describe('Jeux', () => {
  it('le catalogue se filtre par catégorie et par nom', () => {
    TestBed.configureTestingModule({ providers: [provideRouter([]), GAMES] });
    const page = render(Games).componentInstance;
    expect(page.categories()).toEqual(['Battle royale', 'FPS tactique']);
    page.category.set('Battle royale');
    expect(page.shown().map(g => g.name)).toEqual(['Fortnite']);
    page.category.set(''); page.q.set('valo');
    expect(page.shown().map(g => g.name)).toEqual(['VALORANT']);
  });

  it('la fiche d’un jeu classe son contenu, et annonce un jeu inconnu', async () => {
    const api = jasmine.createSpyObj('ApiService', ['game', 'gameItems', 'leaderboard', 'tournaments', 'articles']);
    api.game.and.returnValue(of(GAME));
    api.gameItems.and.returnValue(of([{ id: 1, kind: 'SKIN', name: 'Kuronami' }, { id: 2, kind: 'CHARACTER', name: 'Jett' }]));
    api.leaderboard.and.returnValue(throwError(() => ({ status: 503 })));     // classement arrêté : la fiche s'affiche quand même
    api.tournaments.and.returnValue(of({ content: [] }));
    api.articles.and.returnValue(of({ content: [] }));
    TestBed.configureTestingModule({ providers: [provideRouter([]), GAMES, { provide: ApiService, useValue: api }] });
    const f = render(GameDetail, { slug: 'valorant' });
    await f.whenStable(); f.detectChanges();
    expect(f.componentInstance.kinds().map(k => k.kind)).toEqual(['CHARACTER', 'SKIN']);
    expect(text(f)).toContain('Jett');
    expect(text(f)).not.toContain('Kuronami');
    api.game.and.returnValue(throwError(() => ({ status: 404 })));
    f.componentRef.setInput('slug', 'inconnu');
    await f.whenStable(); f.detectChanges();
    expect(text(f)).toContain('Jeu introuvable');
  });

  it('un visuel absent est remplacé par le dessin du jeu, puis par un dessin neutre', () => {
    @Component({ imports: [Art], template: `<img appArt="data:image/gif;base64,R0lGODlhAQABAAAAACw=" slug="valorant">` }) class Host {}
    const f = render(Host), img = (f.nativeElement as HTMLElement).querySelector('img')!, seen: string[] = [];
    for (let i = 0; i < 3; i++) { img.dispatchEvent(new Event('error')); f.detectChanges(); seen.push(new URL(img.src).pathname); }
    expect(seen).toEqual(['/games/valorant.svg', '/games/default.svg', '/games/default.svg']);
  });

  it('paliers ELO et mise en forme des articles', () => {
    expect([1000, 1050, 1300, 400].map(e => rankOf(e).name)).toEqual(['Argent', 'Or', 'Diamant', 'Bronze']);
    expect(blocks('Intro\n\n## Titre\nTexte')).toEqual([{ title: false, text: 'Intro' }, { title: true, text: 'Titre' }, { title: false, text: 'Texte' }]);
  });
});
