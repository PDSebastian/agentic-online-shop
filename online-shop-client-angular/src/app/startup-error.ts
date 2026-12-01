import { Component, InjectionToken, inject } from '@angular/core';

export const STARTUP_ERROR_MESSAGE = new InjectionToken<string>('STARTUP_ERROR_MESSAGE');

@Component({
  selector: 'app-root',
  template: `
    <div role="alert" data-testid="config-error" class="mx-auto max-w-xl p-8">
      <h1 class="text-xl font-semibold text-destructive">Aplicația nu a putut porni</h1>
      <p class="mt-2 text-sm">{{ message }}</p>
    </div>
  `,
})
export class StartupError {
  protected readonly message = inject(STARTUP_ERROR_MESSAGE);
}
