import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth.service';
import { ToastService } from './core/toast.service';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <aside class="side">
      <a class="brand" routerLink="/dashboard">
        <svg viewBox="0 0 64 64" width="38" height="38"><defs><linearGradient id="lg" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#7c5cff"/><stop offset="1" stop-color="#22d3ee"/></linearGradient></defs><rect width="64" height="64" rx="16" fill="url(#lg)"/><path d="M32 12 50 50h-8l-3-8H25l-3 8h-8z M28 34h8l-4-11z" fill="#080a14"/></svg>
        <span>ARENA<small>Esport platform</small></span>
      </a>

      <nav>
        <a routerLink="/dashboard" routerLinkActive="on">
          <svg viewBox="0 0 24 24"><path d="M3 13h8V3H3zm0 8h8v-6H3zm10 0h8V11h-8zm0-18v6h8V3z"/></svg>Dashboard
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
      </nav>

      @if (auth.user(); as u) {
        <div class="me">
          <div class="av">{{ u.name.charAt(0) }}</div>
          <div class="who">
            <b>{{ u.name }}</b>
            <span class="role" [class]="auth.mainRole()">{{ auth.mainRole() }}</span>
          </div>
          <button class="out" title="Se déconnecter" (click)="auth.logout()">
            <svg viewBox="0 0 24 24" width="18" height="18"><path d="M10 17v-3H3v-4h7V7l5 5zm2-14h7a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-7v-2h7V5h-7z"/></svg>
          </button>
        </div>
      }
    </aside>

    <main><router-outlet /></main>

    <div class="toasts">
      @for (t of toast.toasts(); track t.id) {
        <div class="t" [class.err]="t.kind === 'err'">{{ t.kind === 'ok' ? '✓' : '⚠' }} {{ t.text }}</div>
      }
    </div>
  `,
  styles: [`
    :host { display: grid; grid-template-columns: 252px 1fr; min-height: 100vh; }
    .side { position: sticky; top: 0; height: 100vh; padding: 22px 16px; display: flex; flex-direction: column; gap: 26px;
            background: rgba(8, 10, 20, .72); backdrop-filter: blur(14px); border-right: 1px solid var(--line); }
    .brand { display: flex; align-items: center; gap: 12px; padding: 0 8px; }
    .brand span { font: 700 24px var(--font-display); letter-spacing: 2px; line-height: 1; display: flex; flex-direction: column; }
    .brand small { font: 500 10px Inter, sans-serif; letter-spacing: 1.4px; color: var(--muted); text-transform: uppercase; margin-top: 4px; }
    nav { display: flex; flex-direction: column; gap: 4px; }
    nav a { display: flex; align-items: center; gap: 12px; padding: 11px 14px; border-radius: 12px; color: var(--muted); font-weight: 600; transition: all .18s; }
    nav a svg { width: 20px; height: 20px; fill: currentColor; }
    nav a:hover { color: var(--text); background: var(--surface); }
    nav a.on { color: #fff; background: linear-gradient(135deg, rgba(124,92,255,.35), rgba(34,211,238,.18)); box-shadow: inset 0 0 0 1px rgba(124,92,255,.5); }
    .me { margin-top: auto; display: flex; align-items: center; gap: 10px; padding: 12px; background: var(--surface); border: 1px solid var(--line); border-radius: 14px; }
    .av { width: 38px; height: 38px; border-radius: 50%; background: var(--grad); display: grid; place-items: center; font-weight: 800; color: #fff; text-transform: uppercase; flex: none; }
    .who { display: flex; flex-direction: column; gap: 3px; min-width: 0; flex: 1; }
    .who b { white-space: nowrap; overflow: hidden; text-overflow: ellipsis; font-size: 14px; }
    .role { font-size: 10px; font-weight: 800; letter-spacing: 1px; width: fit-content; padding: 1px 8px; border-radius: 6px; background: var(--surface-2); color: var(--muted); }
    .role.ADMIN { color: #ff7a45; background: rgba(255,122,69,.14); } .role.ORGANIZER { color: #22d3ee; background: rgba(34,211,238,.14); } .role.PLAYER { color: #19e68c; background: rgba(25,230,140,.12); }
    .out { background: none; border: 0; color: var(--muted); cursor: pointer; padding: 6px; border-radius: 8px; } .out svg { fill: currentColor; } .out:hover { color: var(--pink); background: var(--surface-2); }
    main { min-width: 0; }
    .toasts { position: fixed; right: 22px; bottom: 22px; display: flex; flex-direction: column; gap: 10px; z-index: 100; }
    .t { background: #12152b; border: 1px solid var(--line); border-left: 4px solid var(--green); padding: 12px 18px; border-radius: 12px; box-shadow: var(--shadow); max-width: 360px; animation: slide .3s ease; font-weight: 500; }
    .t.err { border-left-color: var(--pink); }
    @keyframes slide { from { transform: translateX(40px); opacity: 0; } }
    @media (max-width: 900px) {
      :host { grid-template-columns: 1fr; }
      .side { position: static; height: auto; flex-direction: row; flex-wrap: wrap; align-items: center; padding: 12px; gap: 10px; }
      nav { flex-direction: row; flex-wrap: wrap; order: 3; width: 100%; } nav a { padding: 8px 12px; }
      .me { margin: 0 0 0 auto; } .who { display: none; } .page { padding: 20px 14px 50px; }
    }
  `],
})
export class App {
  readonly auth = inject(AuthService);
  readonly toast = inject(ToastService);
}
