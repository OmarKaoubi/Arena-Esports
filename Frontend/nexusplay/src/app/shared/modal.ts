import { Component, input, output } from '@angular/core';

@Component({
  selector: 'app-modal',
  template: `
    <div class="ov" (click)="closed.emit()">
      <div class="box card" (click)="$event.stopPropagation()">
        <div class="row spread" style="margin-bottom:18px">
          <h2>{{ title() }}</h2>
          <button class="chip" (click)="closed.emit()" aria-label="Fermer">✕</button>
        </div>
        <ng-content />
      </div>
    </div>
  `,
  styles: [`
    .ov { position: fixed; inset: 0; background: rgba(4, 5, 12, .72); backdrop-filter: blur(6px); display: grid; place-items: center; z-index: 50; padding: 16px; animation: fade .2s; }
    .box { width: min(560px, 100%); max-height: 92vh; overflow: auto; background: #12152b; animation: pop .25s cubic-bezier(.2, 1.2, .4, 1); }
    @keyframes fade { from { opacity: 0 } } @keyframes pop { from { opacity: 0; transform: scale(.94) translateY(10px) } }
  `],
})
export class Modal {
  readonly title = input.required<string>();
  readonly closed = output<void>();
}
