import { CdkMenu, CdkMenuItem, CdkMenuTrigger } from '@angular/cdk/menu';
import { Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { catchError, filter, map, of, switchMap, timer } from 'rxjs';
import { environment } from '../environments/environment';
import { AuthService } from './core/auth.service';
import { StreamSummary } from './models/api.models';
import { StreamApi } from './services/stream.api';
import { Icon } from './shared/icon';
import { ToastHost } from './shared/ui';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, CdkMenu, CdkMenuItem, CdkMenuTrigger, Icon, ToastHost],
  templateUrl: './layout/shell.html',
})
export class App {
  protected readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  protected readonly registration = environment.registrationEnabled;
  protected readonly sites = environment.sites;
  protected readonly menuOpen = signal(false);

  private readonly api = inject(StreamApi);
  /** Sidebar list of the most watched live channels, refreshed every 15 seconds. */
  protected readonly channels = toSignal(
    timer(0, 15000).pipe(
      switchMap(() =>
        this.api.list({ status: 'LIVE', sort: 'viewers', size: 8 }).pipe(
          map((page) => page.items),
          catchError(() => of<StreamSummary[]>([])),
        ),
      ),
    ),
    { initialValue: [] as StreamSummary[] },
  );

  constructor() {
    this.router.events
      .pipe(filter((e) => e instanceof NavigationEnd), takeUntilDestroyed())
      .subscribe(() => this.menuOpen.set(false));
  }

  protected search(event: Event, value: string): void {
    event.preventDefault();
    void this.router.navigate(['/streams'], { queryParams: { q: value.trim() || null } });
  }
}
