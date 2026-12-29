import { Component, effect, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { DatePipe } from '@angular/common';
import { AppNotification } from './core/models';
import { NotificationService } from './core/notification.service';
import { AuthService } from './core/auth.service';
import { ToastService } from './core/toast.service';
import { AvatarService } from './core/avatar.service';
import { config } from './core/config';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, DatePipe],
  template: `
    <aside class="side">
      <a class="brand" routerLink="/dashboard">
        <svg viewBox="0 0 64 64" width="38" height="38"><defs><linearGradient id="lg" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#7c5cff"/><stop offset="1" stop-color="#22d3ee"/></linearGradient></defs><rect width="64" height="64" rx="16" fill="url(#lg)"/><path d="M32 12 50 50h-8l-3-8H25l-3 8h-8z M28 34h8l-4-11z" fill="#080a14"/></svg>
        <span>NEXUSPLAY<small>Esport platform</small></span>
      </a>

      <nav>
        <a routerLink="/dashboard" routerLinkActive="on">
          <svg viewBox="0 0 24 24"><path d="M3 13h8V3H3zm0 8h8v-6H3zm10 0h8V11h-8zm0-18v6h8V3z"/></svg>Dashboard
        </a>
        <a routerLink="/games" routerLinkActive="on">
          <svg viewBox="0 0 24 24"><path d="M7 6h10a5 5 0 0 1 4.9 6l-1.1 5a3 3 0 0 1-5.3 1.1L14 16h-4l-1.5 2.1A3 3 0 0 1 3.200 17l-1.100-5A5 5 0 0 1 7 6m0 3v2H5v2h2v2h2v-2h2v-2H9V9zm9 0a1.300 1.300 0 1 0 0 2.600A1.300 1.300 0 0 0 16 9m2 3a1.300 1.300 0 1 0 0 2.600A1.300 1.300 0 0 0 18 12"/></svg>Jeux
        </a>
        <a routerLink="/tournaments" routerLinkActive="on">
          <svg viewBox="0 0 24 24"><path d="M19 5h-2V3H7v2H5a2 2 0 0 0-2 2v1c0 2.5 1.9 4.6 4.4 4.9A5 5 0 0 0 11 15.9V19H8v2h8v-2h-3v-3.1a5 5 0 0 0 3.6-2C19.1 12.6 21 10.5 21 8V7a2 2 0 0 0-2-2M5 8V7h2v3.8A3 3 0 0 1 5 8m14 0a3 3 0 0 1-2 2.8V7h2z"/></svg>Tournois
        </a>
        <a routerLink="/matches" routerLinkActive="on">
          <svg viewBox="0 0 24 24"><path d="m14.5 4 1.6 1.6-2 2 2.4 2.4 2-2L20 9.6V4zM4 4v5.6L5.6 11l2-2L10 11.4l-2 2L9.6 15H4v5h5.6L11 18.4l2-2 2.4 2.4-2 2 1.6 1.6H20v-5.6L18.4 15l-2 2L14 14.6l2-2L14.4 11H20V4z"/></svg>Matchs
        </a>
        <a routerLink="/leaderboard" routerLinkActive="on">
          <svg viewBox="0 0 24 24"><path d="M16 11V3H8v6H2v12h20V11zm-6-6h4v14h-4zM4 11h4v8H4zm16 8h-4v-6h4z"/></svg>Classement ELO
        </a>
        <a routerLink="/players" routerLinkActive="on" [routerLinkActiveOptions]="{ exact: true }">
          <svg viewBox="0 0 24 24"><path d="M16 11a3 3 0 1 0-3-3 3 3 0 0 0 3 3m-8 0a3 3 0 1 0-3-3 3 3 0 0 0 3 3m0 2c-2.3 0-7 1.2-7 3.5V19h14v-2.5C15 14.2 10.3 13 8 13m8 0c-.3 0-.6 0-1 .1a4.2 4.2 0 0 1 2 3.4V19h6v-2.5c0-2.3-4.7-3.5-7-3.5"/></svg>Joueurs
        </a>
        <a routerLink="/news" routerLinkActive="on">
          <svg viewBox="0 0 24 24"><path d="M4 4h13v14a2 2 0 0 0 2 2H5a3 3 0 0 1-3-3V6a2 2 0 0 1 2-2m2 3v4h9V7zm0 6v2h9v-2zm13-5h3v10a2 2 0 0 1-3 0z"/></svg>Actualités et guides
        </a>
        @if (auth.isAdmin()) {
          <a routerLink="/admin/users" routerLinkActive="on">
            <svg viewBox="0 0 24 24"><path d="M12 1 3 5v6c0 5.5 3.8 10.7 9 12 5.2-1.3 9-6.5 9-12V5zm0 4a3 3 0 1 1-3 3 3 3 0 0 1 3-3m0 13c-2.2 0-4.2-1.1-5.4-2.8.1-1.8 3.6-2.8 5.4-2.8s5.3 1 5.4 2.8A6.4 6.4 0 0 1 12 18"/></svg>Utilisateurs
          </a>
        }
        @if (auth.isLoggedIn()) {
          <a [routerLink]="['/players', auth.playerId()]" routerLinkActive="on">
            <svg viewBox="0 0 24 24"><path d="M12 12a5 5 0 1 0-5-5 5 5 0 0 0 5 5m0 2c-3.3 0-10 1.7-10 5v3h20v-3c0-3.3-6.7-5-10-5"/></svg>Mon profil
          </a>
        }
        <span class="sep">Autres services</span>
        <a [href]="sites.stream">
          <svg viewBox="0 0 24 24"><path d="M17 10.5V7a1 1 0 0 0-1-1H4a1 1 0 0 0-1 1v10a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1v-3.5l4 4v-11z"/></svg>Arena Live
        </a>
        <a [href]="sites.training">
          <svg viewBox="0 0 24 24"><path d="M2 9h2V7h3v10H4v-2H2zm20 0v6h-2v2h-3V7h3v2zM8 11h8v2H8z"/></svg>Smart Training
        </a>
        <a [href]="sites.coaching">
          <svg viewBox="0 0 24 24"><path d="M12 3 1 9l11 6 9-4.9V17h2V9zM5 13.2v4L12 21l7-3.8v-4L12 17z"/></svg>Coaching
        </a>
        <a [href]="sites.store">
          <svg viewBox="0 0 24 24"><path d="M7 18a2 2 0 1 0 0 4 2 2 0 0 0 0-4zm10 0a2 2 0 1 0 0 4 2 2 0 0 0 0-4zM1 2v2h2l3.6 7.6L5.2 14c-.7 1.3.3 3 1.8 3h12v-2H7.4l1.1-2h7.5c.7 0 1.4-.4 1.7-1l3.6-6.5A1 1 0 0 0 20.4 4H5.2l-.9-2z"/></svg>Boutique
        </a>
        <a [href]="sites.recruitment">
          <svg viewBox="0 0 24 24"><path d="M20 6h-4V4a2 2 0 0 0-2-2h-4a2 2 0 0 0-2 2v2H4a2 2 0 0 0-2 2v11a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2M10 4h4v2h-4z"/></svg>Recrutement
        </a>
      </nav>

      @if (auth.user(); as u) {
        <div class="me">
          <a class="av" [routerLink]="['/players', u.id]" title="Mon profil"><img [src]="avatar(u.id, u.name)" alt="" (error)="$any($event.target).style.display='none'" />{{ initials(u.name) }}</a>
          <div class="who">
            <b>{{ u.name }}</b>
            <span class="role" [class]="auth.mainRole()">{{ auth.mainRole() }}</span>
          </div>
          <button class="out bell" title="Notifications" aria-label="Notifications" (click)="togglePanel($event)">
            <svg viewBox="0 0 24 24" width="18" height="18"><path d="M12 22a2.2 2.2 0 0 0 2.2-2.2h-4.4A2.2 2.2 0 0 0 12 22m6-6.5V11a6 6 0 0 0-4.5-5.8V4.5a1.5 1.5 0 0 0-3 0v.7A6 6 0 0 0 6 11v4.5l-2 2V19h16v-1.5z"/></svg>
            @if (notifs.unread() > 0) { <i class="badge">{{ notifs.unread() > 9 ? '9+' : notifs.unread() }}</i> }
          </button>
          <button class="out key" title="Changer mon mot de passe" aria-label="Changer mon mot de passe" (click)="auth.changePassword()">
            <svg viewBox="0 0 24 24" width="18" height="18"><path d="M12.65 10A6 6 0 1 0 12.65 14H17v4h4v-4h2v-4zM7 14a2 2 0 1 1 0-4 2 2 0 0 1 0 4"/></svg>
          </button>
          <button class="out" title="Se déconnecter" (click)="auth.logout()">
            <svg viewBox="0 0 24 24" width="18" height="18"><path d="M10 17v-3H3v-4h7V7l5 5zm2-14h7a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-7v-2h7V5h-7z"/></svg>
          </button>
        </div>
      } @else {
        <div class="me visitor">
          <div class="who">
            <b>Visiteur</b>
            <span class="role VISITOR">VISITOR</span>
            <small class="muted">Lecture seule. Connecte-toi pour t'inscrire à un tournoi.</small>
          </div>
          <button class="btn sm" (click)="auth.login()">Se connecter</button>
          <button class="btn ghost sm" (click)="auth.register()">Créer un compte</button>
        </div>
      }
    </aside>

    @if (panelOpen() && auth.isLoggedIn()) {
      <div class="np-backdrop" (click)="panelOpen.set(false)"></div>
      <section class="np" role="dialog" aria-label="Notifications">
        <header>
          <b>🔔 Notifications</b>
          <button class="lnk" [disabled]="notifs.unread() === 0" (click)="notifs.readAll()">Tout marquer comme lu</button>
        </header>
        <div class="list">
          @for (n of notifs.items(); track n.id) {
            <button class="item" [class.unread]="!n.read" (click)="open(n)">
              <b>{{ n.title }}</b>
              <span>{{ n.message }}</span>
              <small>{{ n.createdAt | date: 'dd/MM HH:mm' }}</small>
            </button>
          } @empty {
            <p class="none">Aucune notification pour le moment.<br />Vous serez prévenu quand un tournoi auquel vous êtes inscrit va commencer, quand un de ses participants passe en direct, ou pour tes séances de coaching et tes candidatures.</p>
          }
        </div>
      </section>
    }

    <main>
      <div class="view"><router-outlet /></div>
      <footer>
        <p><b>NexusPlay</b> est un projet universitaire à but non lucratif. Les noms, logos et visuels des jeux appartiennent à leurs éditeurs respectifs et servent uniquement à les identifier. NexusPlay n'est ni affilié à ces éditeurs, ni approuvé par eux.</p>
        <p>NexusPlay was created under Riot Games' "Legal Jibber Jabber" policy using assets owned by Riot Games. Riot Games does not endorse or sponsor this project.</p>
      </footer>
    </main>

    <div class="toasts">
      @for (t of toast.toasts(); track t.id) {
        <div class="t" [class.err]="t.kind === 'err'">{{ t.kind === 'ok' ? '✓' : '⚠' }} {{ t.text }}</div>
      }
    </div>
  `,
  styles: [`
    :host { display: grid; grid-template-columns: 252px 1fr; min-height: 100vh; }
    .side { position: sticky; top: 0; height: 100vh; padding: 22px 16px; display: flex; flex-direction: column; gap: 20px;
            background: rgba(8, 10, 20, .72); backdrop-filter: blur(14px); border-right: 1px solid var(--line); }
    .brand { display: flex; align-items: center; gap: 12px; padding: 0 8px; }
    .brand span { font: 700 24px var(--font-display); letter-spacing: 2px; line-height: 1; display: flex; flex-direction: column; }
    .brand small { font: 500 10px Inter, sans-serif; letter-spacing: 1.4px; color: var(--muted); text-transform: uppercase; margin-top: 4px; }
    nav { display: flex; flex-direction: column; gap: 2px; overflow-y: auto; scrollbar-width: thin; min-height: 0; margin: 0 -8px; padding: 0 8px; }
    nav a { display: flex; align-items: center; gap: 12px; padding: 9px 14px; border-radius: 12px; color: var(--muted); font-weight: 600; transition: all .18s; }
    nav .sep { margin: 14px 14px 4px; font-size: 11px; letter-spacing: 1.2px; text-transform: uppercase; color: var(--muted); }
    nav a svg { width: 20px; height: 20px; fill: currentColor; }
    nav a:hover { color: var(--text); background: var(--surface); }
    nav a.on { color: #fff; background: linear-gradient(135deg, rgba(124,92,255,.35), rgba(34,211,238,.18)); box-shadow: inset 0 0 0 1px rgba(124,92,255,.5); }
    .me { margin-top: auto; display: flex; flex-wrap: wrap; align-items: center; justify-content: flex-end; gap: 6px 10px; padding: 12px; background: var(--surface); border: 1px solid var(--line); border-radius: 14px; }
    .av { width: 38px; height: 38px; border-radius: 50%; background: var(--grad); display: grid; place-items: center; font-weight: 800; color: #fff; text-transform: uppercase; flex: none; font-size: 14px; position: relative; overflow: hidden; }
    .av img { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; }
    .who { display: flex; flex-direction: column; gap: 3px; min-width: 0; flex: 1 1 calc(100% - 48px); }
    .who b { white-space: nowrap; overflow: hidden; text-overflow: ellipsis; font-size: 14px; }
    .role { font-size: 10px; font-weight: 800; letter-spacing: 1px; width: fit-content; padding: 1px 8px; border-radius: 6px; background: var(--surface-2); color: var(--muted); }
    .role.ADMIN { color: #ff7a45; background: rgba(255,122,69,.14); } .role.ORGANIZER { color: #22d3ee; background: rgba(34,211,238,.14); } .role.PLAYER { color: #19e68c; background: rgba(25,230,140,.12); }
    .role.VISITOR { color: #a5a9c4; background: rgba(165,169,196,.14); }
    .me.visitor { flex-flow: column nowrap; align-items: stretch; justify-content: flex-start; } .me.visitor .who { flex: none; }
    .me.visitor small { line-height: 1.35; font-size: 12px; }
    .out { background: none; border: 0; color: var(--muted); cursor: pointer; padding: 6px; border-radius: 8px; } .out svg { fill: currentColor; } .out:hover { color: var(--pink); background: var(--surface-2); } .out.key:hover { color: var(--cyan); }
    .bell { position: relative; } .bell:hover { color: var(--yellow, #fbbf24); }
    .badge { position: absolute; top: -2px; right: -2px; min-width: 16px; height: 16px; padding: 0 4px; border-radius: 8px; background: var(--pink, #ff3d71); color: #fff; font: 700 10px/16px Inter, sans-serif; font-style: normal; text-align: center; }
    .np-backdrop { position: fixed; inset: 0; z-index: 90; }
    .np { position: fixed; left: 264px; bottom: 18px; width: 370px; max-height: 70vh; display: flex; flex-direction: column; z-index: 95; background: #12152b; border: 1px solid var(--line); border-radius: 16px; box-shadow: var(--shadow); overflow: hidden; animation: slide .2s ease; }
    .np header { display: flex; align-items: center; justify-content: space-between; padding: 14px 16px; border-bottom: 1px solid var(--line); }
    .np .lnk { background: none; border: 0; color: var(--cyan, #22d3ee); cursor: pointer; font-size: 12px; font-weight: 600; } .np .lnk:disabled { opacity: .4; cursor: default; }
    .np .list { overflow-y: auto; }
    .np .item { display: flex; flex-direction: column; gap: 4px; width: 100%; text-align: left; padding: 12px 16px; background: none; border: 0; border-bottom: 1px solid var(--line); color: var(--text); cursor: pointer; }
    .np .item:hover { background: var(--surface); }
    .np .item.unread { background: rgba(124,92,255,.12); box-shadow: inset 3px 0 0 var(--violet, #7c5cff); }
    .np .item span { color: var(--muted); font-size: 13px; line-height: 1.35; } .np .item small { color: var(--muted); font-size: 11px; }
    .np .none { padding: 26px 18px; text-align: center; color: var(--muted); font-size: 13px; line-height: 1.5; }
    main { min-width: 0; display: flex; flex-direction: column; } .view { flex: 1; }
    footer { padding: 22px 34px 30px; border-top: 1px solid var(--line); color: var(--muted); font-size: 12px; } footer p { max-width: 92ch; margin: 0 0 6px; }
    .toasts { position: fixed; right: 22px; bottom: 22px; display: flex; flex-direction: column; gap: 10px; z-index: 100; }
    .t { background: #12152b; border: 1px solid var(--line); border-left: 4px solid var(--green); padding: 12px 18px; border-radius: 12px; box-shadow: var(--shadow); max-width: 360px; animation: slide .3s ease; font-weight: 500; }
    .t.err { border-left-color: var(--pink); }
    @keyframes slide { from { transform: translateX(40px); opacity: 0; } }
    @media (max-width: 900px) {
      :host { grid-template-columns: minmax(0, 1fr); }
      .side { position: static; height: auto; flex-direction: row; flex-wrap: wrap; align-items: center; padding: 12px; gap: 10px; }
      nav { flex-direction: row; order: 3; width: 100%; margin: 0; padding: 0 0 4px; overflow-x: auto; } nav a { padding: 8px 12px; white-space: nowrap; } nav .sep { display: none; } footer { padding: 18px 16px 24px; }
      .me { margin: 0 0 0 auto; flex-wrap: nowrap; } .who { display: none; } .page { padding: 20px 14px 50px; }
      .np { left: 10px; right: 10px; width: auto; bottom: 10px; }
    }
  `],
})
export class App {
  readonly auth = inject(AuthService);
  readonly toast = inject(ToastService);
  private readonly avatars = inject(AvatarService);
  readonly notifs = inject(NotificationService);
  private readonly router = inject(Router);
  readonly panelOpen = signal(false);
  readonly sites = config.sites;

  constructor() {
    // les notifications n'existent que pour un utilisateur connecté : on les charge / les arrête avec la session
    effect(() => { if (this.auth.isLoggedIn()) this.notifs.start(); else this.notifs.stop(); });
  }

  togglePanel(e: Event) {
    e.stopPropagation();
    this.panelOpen.update(v => !v);
    if (this.panelOpen()) this.notifs.refresh();
  }

  open(n: AppNotification) {
    this.panelOpen.set(false);
    if (n.streamId) return this.notifs.read(n, () => window.location.assign(`${this.sites.stream}/streams/${n.streamId}`));
    if (n.type.startsWith('COACHING_')) {
      const forCoach = n.type === 'COACHING_BOOKED' || n.type === 'COACHING_CANCELLED_BY_PLAYER';
      return this.notifs.read(n, () => window.location.assign(this.sites.coaching + (forCoach ? '/coach' : '/mes-reservations')));
    }
    if (n.type.startsWith('APPLICATION_')) return this.notifs.read(n, () => window.location.assign(this.sites.recruitment + '/candidatures'));
    this.notifs.read(n);
    if (n.tournamentId) this.router.navigate(['/tournaments', n.tournamentId]);
  }
  avatar(id: string, name: string) { return this.avatars.url(id, name); }
  initials(name: string) {
    const p = name.trim().split(/\s+/);
    return ((p[0]?.[0] ?? '?') + (p.length > 1 ? p[p.length - 1][0] : '')).toUpperCase();
  }
}
