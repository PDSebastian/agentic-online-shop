import { Component } from '@angular/core';
import { AlertDirective } from '../../shared/ui/alert';

@Component({
  imports: [AlertDirective],
  template: `<div appAlert variant="destructive">Nu ai permisiunea să vezi această pagină.</div>`,
})
export class ForbiddenPage {}
