import { Component } from '@angular/core';
import { AppLayout } from './shared/layout/app-layout';

@Component({
  selector: 'app-root',
  imports: [AppLayout],
  template: '<app-layout />',
})
export class App {}
