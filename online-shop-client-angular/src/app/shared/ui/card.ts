import { Directive } from '@angular/core';

@Directive({
  selector: '[appCard]',
  host: { class: 'block rounded-lg border border-border bg-background' },
})
export class CardDirective {}

@Directive({
  selector: '[appCardHeader]',
  host: { class: 'flex flex-col gap-1 p-4' },
})
export class CardHeaderDirective {}

@Directive({
  selector: '[appCardTitle]',
  host: { class: 'font-semibold leading-tight' },
})
export class CardTitleDirective {}

@Directive({
  selector: '[appCardContent]',
  host: { class: 'block p-4 pt-0' },
})
export class CardContentDirective {}

@Directive({
  selector: '[appCardFooter]',
  host: { class: 'flex items-center gap-2 p-4 pt-0' },
})
export class CardFooterDirective {}
