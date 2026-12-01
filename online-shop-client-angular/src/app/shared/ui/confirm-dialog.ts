import { Component, ElementRef, effect, input, output, viewChild } from '@angular/core';
import { ButtonDirective } from './button';

@Component({
  selector: 'app-confirm-dialog',
  imports: [ButtonDirective],
  template: `
    <dialog
      #dialog
      class="m-auto w-[calc(100%-2rem)] max-w-md rounded-lg bg-background p-6 backdrop:bg-black/40"
      aria-labelledby="confirm-dialog-title"
      aria-describedby="confirm-dialog-description"
      (close)="cancelled.emit()"
    >
      <div class="flex flex-col gap-4">
        <h2 id="confirm-dialog-title" class="text-lg font-semibold">{{ title() }}</h2>
        <p id="confirm-dialog-description" class="text-sm text-muted-foreground">
          {{ description() }}
        </p>
        <div class="flex justify-end gap-2">
          <button appButton variant="outline" type="button" (click)="cancelled.emit()">
            Anulează
          </button>
          <button appButton variant="destructive" type="button" (click)="confirmed.emit()">
            {{ confirmLabel() }}
          </button>
        </div>
      </div>
    </dialog>
  `,
})
export class ConfirmDialogComponent {
  readonly open = input.required<boolean>();
  readonly title = input.required<string>();
  readonly description = input.required<string>();
  readonly confirmLabel = input('Confirmă');

  readonly confirmed = output();
  readonly cancelled = output();

  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');

  constructor() {
    effect(() => {
      const element = this.dialog().nativeElement;
      if (this.open() && !element.open) {
        element.showModal();
      } else if (!this.open() && element.open) {
        element.close();
      }
    });
  }
}
