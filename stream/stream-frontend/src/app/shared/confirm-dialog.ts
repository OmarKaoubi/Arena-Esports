import { Dialog, DialogRef, DIALOG_DATA } from '@angular/cdk/dialog';
import { Component, Injectable, inject } from '@angular/core';
import { firstValueFrom } from 'rxjs';

export interface ConfirmData { heading: string; text: string; action: string; }

@Component({
  selector: 'app-confirm',
  template: `
    <div class="modal">
      <h2 id="confirm-title">{{ data.heading }}</h2>
      <p>{{ data.text }}</p>
      <div class="actions end">
        <button type="button" class="btn" (click)="ref.close(false)">Cancel</button>
        <button type="button" class="btn btn-danger" (click)="ref.close(true)">{{ data.action }}</button>
      </div>
    </div>`,
})
export class ConfirmDialog {
  protected readonly data = inject<ConfirmData>(DIALOG_DATA);
  protected readonly ref = inject<DialogRef<boolean>>(DialogRef);
}

/** Asks before anything destructive. */
@Injectable({ providedIn: 'root' })
export class Confirm {
  private readonly dialog = inject(Dialog);

  async ask(data: ConfirmData): Promise<boolean> {
    const ref = this.dialog.open<boolean>(ConfirmDialog, { data, ariaLabelledBy: 'confirm-title' });
    return (await firstValueFrom(ref.closed)) === true;
  }
}
