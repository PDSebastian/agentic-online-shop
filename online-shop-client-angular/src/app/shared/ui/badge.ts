import { Directive } from '@angular/core';

@Directive({
  selector: '[appBadge]',
  host: {
    class: 'inline-flex items-center rounded-full bg-muted px-2.5 py-0.5 text-xs font-medium',
  },
})
export class BadgeDirective {}
