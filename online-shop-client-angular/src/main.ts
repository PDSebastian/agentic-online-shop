import { bootstrapApplication } from '@angular/platform-browser';
import { appConfig } from './app/app.config';
import { App } from './app/app';
import { STARTUP_ERROR_MESSAGE, StartupError } from './app/startup-error';

bootstrapApplication(App, appConfig).catch((error: unknown) => {
  console.error(error);
  const message = error instanceof Error ? error.message : 'Configurarea nu a putut fi citită.';
  document.body.replaceChildren(document.createElement('app-root'));
  bootstrapApplication(StartupError, {
    providers: [{ provide: STARTUP_ERROR_MESSAGE, useValue: message }],
  }).catch((fallback: unknown) => console.error(fallback));
});
