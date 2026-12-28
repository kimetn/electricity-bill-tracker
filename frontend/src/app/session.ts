import { Component, inject, signal } from '@angular/core';
import { HttpClient, HttpInterceptorFn, HttpParams } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { App } from './app';
import { API } from './upload';

let csrf = '';
export const localSession: HttpInterceptorFn = (req, next) => {
  const api = inject(API);
  if (!req.url.startsWith(api + '/')) return next(req);
  return next(
    req.clone({
      withCredentials: true,
      setHeaders: csrf && req.method === 'POST' ? { 'X-CSRF-TOKEN': csrf } : {},
    }),
  );
};

@Component({
  selector: 'app-root',
  imports: [FormsModule, App],
  template: `
    @if (mode() === 'loading') {
      <p role="status">Connecting to local tracker…</p>
    }
    @if (mode() === 'offline') {
      <p role="alert">Backend unavailable. Start the server and refresh.</p>
    }
    @if (mode() === 'login') {
      <form (ngSubmit)="submit('login')">
        <h1>Electricity Bill Tracker</h1>
        <label>Username<input name="user" autocomplete="username" [(ngModel)]="username" /></label>
        <label
          >Password<input
            type="password"
            name="secret"
            autocomplete="current-password"
            [(ngModel)]="password"
        /></label>
        <p>
          Use 3–48 letters, digits or underscores for your username. Passwords require at least 12
          characters and at most 72 UTF-8 bytes.
        </p>
        <button [disabled]="busy()">Sign in</button>
        <button type="button" [disabled]="busy()" (click)="submit('register')">Register</button>
        <p role="status">{{ status() }}</p>
      </form>
    }
    @if (mode() === 'account') {
      <button (click)="submit('logout')">Sign out</button>
      <p role="status">{{ status() }}</p>
    }
    @if (mode() === 'guest' || mode() === 'account' || mode() === 'offline') {
      <tracker-dashboard />
    }
  `,
  styles: `
    form {
      max-width: 400px;
      margin: 8vh auto;
      background: white;
      padding: 24px;
      border-radius: 16px;
    }
    input {
      display: block;
      padding: 12px;
      margin: 8px 0;
      width: 100%;
      box-sizing: border-box;
    }
    button {
      margin: 6px;
      padding: 12px;
      border: 0;
      border-radius: 8px;
      color: white;
      background: #174eb6;
      cursor: pointer;
    }
  `,
})
export class Session {
  http = inject(HttpClient);
  api = inject(API);
  mode = signal('loading');
  username = '';
  password = '';
  busy = signal(false);
  status = signal('');
  constructor() {
    this.http
      .get<{ required: boolean; authenticated: boolean; token: string }>(this.api + '/session')
      .subscribe({
        next: (r) => {
          csrf = r.token || '';
          this.mode.set(r.required ? (r.authenticated ? 'account' : 'login') : 'guest');
        },
        error: () => this.mode.set('offline'),
      });
  }
  submit(action: string) {
    if (this.busy()) return;
    this.busy.set(true);
    const body = new HttpParams().set('username', this.username).set('password', this.password);
    this.password = '';
    this.http.post(this.api + '/' + action, body).subscribe({
      next: () => {
        this.busy.set(false);
        if (action === 'register') this.status.set('Registered. Enter your password to sign in.');
        else location.reload();
      },
      error: () => {
        this.busy.set(false);
        this.status.set('Request failed. Check credentials or refresh the session.');
      },
    });
  }
}
