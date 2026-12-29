import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Subject, debounceTime } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { AdminUser, UserStatus } from '../../core/models';
import { ToastService } from '../../core/toast.service';
import { Modal } from '../../shared/modal';
import { Pagination } from '../../shared/pagination';
import { Player } from '../../shared/player';

type Action = { kind: 'block' | 'unblock' | 'delete'; user: AdminUser };

/** Gestion des comptes (réservée à l'administrateur) : bloquer, débloquer, supprimer. */
@Component({
  selector: 'app-admin-users',
  imports: [FormsModule, RouterLink, DatePipe, Pagination, Player, Modal],
  template: `
    <div class="page">
      <div class="page-head">
        <div><h1>Utilisateurs</h1><p>Bloque un compte (réversible) ou supprime-le (définitif, le profil est anonymisé).</p></div>
        <input class="search" placeholder="🔍 Nom, pseudo ou e-mail…" [ngModel]="q()" (ngModelChange)="search$.next($event)">
      </div>

      <div class="chips" style="margin-bottom:20px">
        @for (f of filters; track f.value) {
          <button class="chip" [class.on]="status() === f.value" (click)="setStatus(f.value)">{{ f.label }}</button>
        }
      </div>

      <div class="card" style="padding:6px 8px">
        <table>
          <thead><tr><th>Utilisateur</th><th>E-mail</th><th>Inscrit le</th><th>Statut</th><th style="text-align:right">Actions</th></tr></thead>
          <tbody>
            @for (u of items(); track u.id) {
              <tr [class.dim]="u.status !== 'ACTIVE'">
                <td>
                  <a class="who" [routerLink]="['/players', u.id]">
                    <app-player [id]="u.id" [name]="u.displayName" [size]="34" [label]="false" />
                    <span><b>{{ u.displayName }}</b><small class="muted">&#64;{{ u.username }}</small></span>
                  </a>
                </td>
                <td class="muted">{{ u.email ?? '—' }}</td>
                <td class="muted">{{ u.createdAt | date: 'd MMM y' }}</td>
                <td><span class="st" [class]="u.status">{{ label(u.status) }}</span></td>
                <td class="act">
                  @if (u.id === auth.playerId()) {
                    <span class="muted small">C'est toi</span>
                  } @else if (u.status === 'ACTIVE') {
                    <button class="btn ghost sm" (click)="ask('block', u)">🚫 Bloquer</button>
                    <button class="btn ghost sm danger" (click)="ask('delete', u)">🗑 Supprimer</button>
                  } @else if (u.status === 'BLOCKED') {
                    <button class="btn ghost sm" (click)="ask('unblock', u)">✅ Débloquer</button>
                    <button class="btn ghost sm danger" (click)="ask('delete', u)">🗑 Supprimer</button>
                  } @else {
                    <span class="muted small">Supprimé</span>
                  }
                </td>
              </tr>
            } @empty {
              <tr><td colspan="5"><div class="empty" style="border:0">{{ loading() ? 'Chargement…' : 'Aucun utilisateur trouvé.' }}</div></td></tr>
            }
          </tbody>
        </table>
      </div>
      <app-pagination [page]="page()" [totalPages]="totalPages()" [total]="total()" (go)="goTo($event)" />

      @if (pending(); as a) {
        <app-modal [title]="titleOf(a)" (closed)="pending.set(null)">
          <p style="margin:0 0 18px">{{ messageOf(a) }}</p>
          <div class="row" style="justify-content:flex-end">
            <button class="btn ghost" (click)="pending.set(null)">Annuler</button>
            <button class="btn" [class.danger-fill]="a.kind === 'delete'" [disabled]="working()" (click)="confirm()">{{ confirmLabel(a) }}</button>
          </div>
        </app-modal>
      }
    </div>
  `,
  styles: [`
    .search { max-width: 300px; }
    .who { display: flex; align-items: center; gap: 12px; } .who span { display: flex; flex-direction: column; gap: 2px; }
    tr.dim .who { opacity: .55; }
    .act { text-align: right; white-space: nowrap; display: flex; gap: 8px; justify-content: flex-end; align-items: center; }
    .btn.danger { background: rgba(255,61,113,.14); color: #ff7a95; border: 1px solid rgba(255,61,113,.55); box-shadow: none; font-weight: 700; }
    .btn.danger:hover:not(:disabled) { background: #ff3d71; color: #fff; }
    .danger-fill { background: #ff3d71; color: #fff; }
    .st { font-size: 11px; font-weight: 800; letter-spacing: .6px; padding: 3px 10px; border-radius: 999px; text-transform: uppercase; }
    .st.ACTIVE { color: #19e68c; background: rgba(25,230,140,.12); }
    .st.BLOCKED { color: #ffb020; background: rgba(255,176,32,.14); }
    .st.DELETED { color: var(--muted); background: var(--surface-2); }
  `],
})
export class AdminUsers {
  private readonly api = inject(ApiService);
  private readonly toast = inject(ToastService);
  readonly auth = inject(AuthService);

  readonly filters: { value: UserStatus | ''; label: string }[] = [
    { value: '', label: 'Tous' }, { value: 'ACTIVE', label: 'Actifs' },
    { value: 'BLOCKED', label: 'Bloqués' }, { value: 'DELETED', label: 'Supprimés' },
  ];
  readonly items = signal<AdminUser[]>([]);
  readonly loading = signal(true);
  readonly working = signal(false);
  readonly q = signal('');
  readonly status = signal<UserStatus | ''>('');
  readonly page = signal(0);
  readonly totalPages = signal(0);
  readonly total = signal(0);
  readonly pending = signal<Action | null>(null);
  readonly search$ = new Subject<string>();

  constructor() {
    this.search$.pipe(debounceTime(300)).subscribe(v => { this.q.set(v); this.page.set(0); this.load(); });
    this.load();
  }

  load() {
    this.loading.set(true);
    this.api.adminUsers({ q: this.q(), status: this.status(), page: this.page(), size: 12 }).subscribe({
      next: r => { this.items.set(r.content); this.totalPages.set(r.totalPages); this.total.set(r.totalElements); this.loading.set(false); },
      error: () => this.loading.set(false),
    });
  }
  setStatus(s: UserStatus | '') { this.status.set(s); this.page.set(0); this.load(); }
  goTo(p: number) { this.page.set(p); this.load(); }

  label(s: UserStatus) { return s === 'ACTIVE' ? 'Actif' : s === 'BLOCKED' ? 'Bloqué' : 'Supprimé'; }
  ask(kind: Action['kind'], user: AdminUser) { this.pending.set({ kind, user }); }
  titleOf(a: Action) { return a.kind === 'block' ? 'Bloquer ce compte ?' : a.kind === 'unblock' ? 'Débloquer ce compte ?' : 'Supprimer ce compte ?'; }
  confirmLabel(a: Action) { return a.kind === 'block' ? 'Bloquer' : a.kind === 'unblock' ? 'Débloquer' : 'Supprimer définitivement'; }
  messageOf(a: Action) {
    const n = `${a.user.displayName} (@${a.user.username})`;
    return a.kind === 'block' ? `${n} ne pourra plus se connecter et sera déconnecté tout de suite. Tu pourras le débloquer à tout moment.`
      : a.kind === 'unblock' ? `${n} pourra de nouveau se connecter.`
      : `${n} sera supprimé : le compte disparaît et le profil devient « Joueur supprimé ». Les matchs terminés et le classement sont conservés. Cette action est irréversible.`;
  }

  confirm() {
    const a = this.pending();
    if (!a) return;
    this.working.set(true);
    const call = a.kind === 'block' ? this.api.blockUser(a.user.id) : a.kind === 'unblock' ? this.api.unblockUser(a.user.id) : this.api.deleteUser(a.user.id);
    call.subscribe({
      next: () => {
        this.working.set(false); this.pending.set(null);
        this.toast.ok(a.kind === 'block' ? 'Compte bloqué 🚫' : a.kind === 'unblock' ? 'Compte débloqué ✅' : 'Compte supprimé 🗑');
        this.load();
      },
      error: () => { this.working.set(false); this.pending.set(null); },   // le message du serveur est affiché par l'intercepteur
    });
  }
}
