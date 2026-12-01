import { Directive, computed, input } from '@angular/core';

const variants = {
  default: 'border-border bg-muted',
  destructive: 'border-destructive/40 bg-red-50 text-destructive',
};

@Directive({
  selector: '[appAlert]',
  host: { role: 'alert', '[class]': 'classes()' },
})
export class AlertDirective {
  readonly variant = input<keyof typeof variants>('default');

  protected readonly classes = computed(
    () => `block rounded-md border px-4 py-3 text-sm ${variants[this.variant()]}`,
  );
}
