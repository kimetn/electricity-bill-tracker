import { bootstrapApplication } from '@angular/platform-browser';
import { appConfig } from './app/app.config';
import { Session as App } from './app/session';

bootstrapApplication(App, appConfig)
  .catch((err) => console.error(err));
