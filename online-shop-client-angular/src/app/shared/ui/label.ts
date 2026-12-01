import { Directive } from '@angular/core';

@Directive({
  selector: 'label[appLabel]',
  host: { class: 'text-sm font-medium' },
})
export class LabelDirective {}
