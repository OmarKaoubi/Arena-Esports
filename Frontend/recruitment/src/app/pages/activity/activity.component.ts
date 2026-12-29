import { Component, OnDestroy, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { catchError, forkJoin, of } from 'rxjs';
import { Activity, Kind, STATUS, buildActivity, dayLabel } from '../../activity';
import { config } from '../../auth';
import { Application, EventEntry, Opening, PartnerResult, errorMessage } from '../../models';
import { PlatformService } from '../../platform.service';
import { RecruitmentService } from '../../recruitment.service';

interface Coaching { offerId: number; coachId: string; title: string; level: string; price: number; durationMinutes: number; freeSlots: number }

const PAGE = 15;

@Component({
  selector: 'app-activity',
  imports: [FormsModule],
  template: `
    <div class="page-head">
      <div>
        <h1 class="page-title">Activité</h1>
        <p class="page-sub">Ce qui se passe autour du recrutement : offres, candidatures, matchs et coaching.</p>
      </div>
      <div class="live"><span></span> En direct</div>
    </div>

    @if (error()) { <div class="error-box">{{ error() }}</div> }

    <div class="tiles">
      <div class="tile"><b>{{ open() }}</b> offres ouvertes</div>
      <div class="tile"><b>{{ count('PENDING') }}</b> candidatures à traiter</div>
      <div class="tile"><b>{{ count('ACCEPTED') }}</b> joueurs recrutés</div>
    </div>

    <div class="columns">
      <section class="panel">
        <div class="filters">
          @for (f of filters; track f.kind) {
            <button class="chip" [class.on]="kind() === f.kind" [attr.aria-pressed]="kind() === f.kind" (click)="choose(f.kind)">{{ f.label }}</button>
          }
        </div>
        @for (d of days(); track d.label) {
          <h3 class="day">{{ d.label }}</h3>
          <ul class="feed">
            @for (a of d.items; track $index) {
              <li>
                <span class="ico" [class]="a.kind" aria-hidden="true">{{ a.icon }}</span>
                <div class="what">
                  <div>{{ sentence(a) }}</div>
                  @if (a.detail) { <div class="by">{{ a.detail }}</div> }
                </div>
                @if (a.status; as s) { <span class="badge" [class]="status[s].badge">{{ status[s].label }}</span> }
                <time>{{ hour(a.at) }}</time>
              </li>
            }
          </ul>
        } @empty { <p class="empty">{{ loading() ? 'Chargement…' : 'Rien à afficher pour le moment.' }}</p> }
        @if (shown().length > limit()) { <button class="btn btn-ghost more" (click)="limit.set(limit() + ${PAGE})">Voir plus</button> }
      </section>

      <aside class="panel">
        <h3 class="section">Autour d'une offre</h3>
        <p class="by">Le tournoi lié et les coachs qui peuvent aider les candidats.</p>
        <select aria-label="Offre" [ngModel]="selected()" (ngModelChange)="select($event)">
          @for (o of openings(); track o.id) { <option [ngValue]="o.id">{{ o.title }}</option> }
        </select>

        <div class="box">
          <div class="box-head"><strong>🏆 Tournoi</strong> @if (tournamentLink()) { <span class="dot" [class.off]="!tournamentLink()!.available">{{ tournamentLink()!.available ? 'En ligne' : 'Ne répond pas' }}</span> }</div>
          @if (tournament(); as t) {
            <p>{{ t.name }} <span class="badge badge-grey">{{ tournamentStatus[t.status] ?? t.status }}</span></p>
            @if (platform.sites; as s) { <a [href]="s.tournaments + '/tournaments/' + t.id">Voir le tournoi</a> }
          } @else if (tournamentLink() && !tournamentLink()!.available) {
            <p class="by">Les tournois sont momentanément indisponibles.</p>
          } @else { <p class="by">Aucun tournoi lié à cette offre.</p> }
        </div>

        <div class="box">
          <div class="box-head"><strong>🎓 Coaching</strong> @if (coachingLink()) { <span class="dot" [class.off]="!coachingLink()!.available">{{ coachingLink()!.available ? 'En ligne' : 'Ne répond pas' }}</span> }</div>
          @for (c of coaching(); track c.offerId) {
            <p>{{ c.title }} <span class="by">avec {{ platform.name(c.coachId) }}</span></p>
            <div class="by">{{ levels[c.level] ?? c.level }} · {{ c.durationMinutes }} min · {{ c.price }} € · {{ c.freeSlots ? c.freeSlots + ' créneau(x) libre(s)' : 'complet' }}</div>
          } @empty {
            <p class="by">{{ coachingLink() && !coachingLink()!.available ? 'Le coaching est momentanément indisponible.' : 'Aucun coach pour ce jeu.' }}</p>
          }
        </div>
      </aside>
    </div>
  `,
  styles: `
    .live { display: flex; align-items: center; gap: 8px; color: var(--green); font-size: 14px; }
    .live span { width: 9px; height: 9px; border-radius: 50%; background: var(--green); }
    .tiles { display: grid; grid-template-columns: repeat(3, 1fr); gap: 16px; margin-bottom: 20px; }
    .tile { background: var(--panel); border: 1px solid var(--border); border-radius: 16px; padding: 16px 20px; color: var(--muted); font-size: 14px; }
    .tile b { font: 700 28px 'Rajdhani', sans-serif; color: var(--text); margin-right: 6px; }
    .columns { display: grid; grid-template-columns: minmax(0, 1fr) 330px; gap: 20px; align-items: start; }
    .filters { display: flex; flex-wrap: wrap; gap: 8px; }
    .chip { background: var(--panel2); color: var(--muted); border: 1px solid var(--border); border-radius: 999px; padding: 7px 14px; cursor: pointer; font: 600 13px 'Inter', sans-serif; }
    .chip.on { color: #fff; border-color: var(--primary); background: rgba(109, 108, 246, .28); }
    .day { margin: 22px 0 4px; font-size: 17px; color: var(--muted); }
    .day::first-letter { text-transform: uppercase; }
    .feed { list-style: none; margin: 0; padding: 0; }
    .feed li { display: flex; align-items: center; gap: 14px; padding: 12px 0; border-bottom: 1px solid var(--border); font-size: 14px; }
    .feed li:last-child { border-bottom: 0; }
    .ico { width: 38px; height: 38px; border-radius: 12px; display: grid; place-items: center; font-size: 17px; flex-shrink: 0; background: rgba(109, 108, 246, .18); }
    .ico.candidature { background: rgba(34, 211, 238, .15); } .ico.match { background: rgba(251, 191, 36, .15); }
    .ico.coaching { background: rgba(34, 224, 138, .15); } .ico.compte { background: rgba(154, 160, 189, .15); }
    .badge { white-space: nowrap; }
    .what { flex: 1; min-width: 0; overflow-wrap: anywhere; }
    time { color: var(--muted); font-size: 13px; }
    .more { margin-top: 14px; width: 100%; }
    aside select { margin: 14px 0 4px; }
    .box { margin-top: 12px; padding: 14px; border: 1px solid var(--border); border-radius: 12px; background: var(--panel2); font-size: 14px; }
    .box p { margin: 10px 0 4px; }
    .box-head { display: flex; justify-content: space-between; align-items: center; }
    .dot { color: var(--green); font-size: 12px; } .dot::before { content: '● '; } .dot.off { color: var(--red); }
    @media (max-width: 1150px) { .columns { grid-template-columns: minmax(0, 1fr); } }
    @media (max-width: 600px) { .tiles { grid-template-columns: 1fr; gap: 8px; } .tile { padding: 8px 16px; } .feed li { flex-wrap: wrap; gap: 10px; } .what { flex-basis: 70%; } }
  `,
})
export class ActivityComponent implements OnInit, OnDestroy {
  private service = inject(RecruitmentService);
  platform = inject(PlatformService);
  private timer: ReturnType<typeof setInterval> | undefined;

  status = STATUS;
  levels: Record<string, string> = { BEGINNER: 'Débutant', INTERMEDIATE: 'Intermédiaire', ADVANCED: 'Avancé', PRO: 'Pro' };
  tournamentStatus: Record<string, string> = { DRAFT: 'En préparation', OPEN: 'Inscriptions ouvertes', IN_PROGRESS: 'En cours', FINISHED: 'Terminé', CANCELLED: 'Annulé' };
  filters: { kind: Kind | ''; label: string }[] = [
    { kind: '', label: 'Tout' }, { kind: 'offre', label: 'Offres' }, { kind: 'candidature', label: 'Candidatures' },
    { kind: 'match', label: 'Matchs' }, { kind: 'coaching', label: 'Coaching' },
  ];

  openings = signal<Opening[]>([]);
  private applications = signal<Application[]>([]);
  private events = signal<EventEntry[]>([]);
  private partners = signal<Record<string, PartnerResult>>({});
  selected = signal<number | null>(null);
  loading = signal(true);
  error = signal('');
  kind = signal<Kind | ''>('');
  limit = signal(PAGE);

  open = computed(() => this.openings().filter((o) => o.status === 'OPEN').length);
  private activity = computed(() => buildActivity(this.openings(), this.applications(), this.events()));
  shown = computed(() => this.activity().filter((a) => !this.kind() || a.kind === this.kind()));
  days = computed(() => {
    const days: { label: string; items: Activity[] }[] = [];
    for (const a of this.shown().slice(0, this.limit())) {
      const label = dayLabel(a.at);
      if (days.at(-1)?.label !== label) days.push({ label, items: [] });
      days.at(-1)!.items.push(a);
    }
    return days;
  });

  tournamentLink = computed(() => this.partners()['tournament'] as PartnerResult | undefined);
  coachingLink = computed(() => this.partners()['coaching'] as PartnerResult | undefined);
  tournament = computed(() => (this.tournamentLink()?.data ?? null) as { id: number; name: string; status: string } | null);
  coaching = computed(() => (this.coachingLink()?.data ?? []) as Coaching[]);

  ngOnInit(): void {
    this.refresh();
    this.timer = setInterval(() => this.refresh(), 5000);
  }
  ngOnDestroy(): void { clearInterval(this.timer); }

  count(status: Application['status']): number { return this.applications().filter((a) => a.status === status).length; }
  choose(kind: Kind | ''): void { this.kind.set(kind); this.limit.set(PAGE); }
  sentence(a: Activity): string { return a.text.replace(/\{(\d)\}/g, (_, i) => this.platform.name(a.people[+i])); }
  hour(at: Date): string { return at.toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' }); }

  select(id: number): void {
    this.selected.set(id);
    this.service.getEcosystem(id).subscribe({
      next: (r) => {
        if (this.selected() !== id) return;
        this.partners.set(r);
        this.platform.load(this.coaching().map((c) => c.coachId));
      },
      error: (e) => this.error.set(errorMessage(e)),
    });
  }

  private refresh(): void {
    forkJoin({
      openings: this.service.getOpenings(),
      applications: this.service.getApplications(),
      // sans le journal, les offres et les candidatures restent affichées
      events: this.service.getEvents().pipe(catchError(() => of<EventEntry[]>([]))),
    }).subscribe({
      next: ({ openings, applications, events }) => {
        this.openings.set(openings);
        this.applications.set(applications);
        this.events.set(events);
        this.loading.set(false);
        this.error.set('');
        if (config.securityEnabled) this.platform.load(this.activity().flatMap((a) => a.people));
        if (this.selected() === null && openings.length) this.select((openings.find((o) => o.tournamentId) ?? openings[0]).id);
      },
      error: (e) => { this.loading.set(false); this.error.set(errorMessage(e)); },
    });
  }
}
