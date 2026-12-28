import { Component, output, inject, InjectionToken, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { finalize } from 'rxjs';

export interface History {
  bills: { date: string; end: string; kwh: number; cost: number }[];
  days: { date: string; kwh: number; missing: number }[];
  duplicates: number;
  corrections: number;
}
export const API = new InjectionToken<string>('API', {
  factory: () => 'http://localhost:8080/api',
});

@Component({
  selector: 'app-upload',
  template: ` <section aria-labelledby="upload">
    <h2 id="upload">Upload Electricity Data</h2>
    <div
      class="drop"
      (dragover)="$event.preventDefault()"
      (drop)="$event.preventDefault(); select($event.dataTransfer?.files)"
    >
      Drop a Con Edison CSV or ZIP here · 5 MB maximum
      <input
        hidden
        #picker
        type="file"
        accept=".csv,.zip"
        (change)="select(picker.files); picker.value = ''"
      />
      <button [disabled]="busy()" (click)="picker.click()">Browse Files</button>
    </div>
    @if (file; as chosen) {
      <p>
        {{ chosen.name }} · {{ chosen.size }} bytes
        <button [disabled]="busy()" (click)="select(null)">Remove</button>
        <button class="primary" [disabled]="busy()" (click)="send()">
          {{ busy() ? 'Uploading…' : failed() ? 'Retry' : 'Upload' }}
        </button>
      </p>
    }
    <div role="status" [class.error]="failed()">{{ message() }}</div>
  </section>`,
  styles: `
    section {
      background: white;
      border-radius: 16px;
      padding: 18px;
      margin-bottom: 20px;
      overflow-wrap: anywhere;
    }
    h2 {
      font-size: 18px;
      margin-top: 0;
    }
    .drop {
      border: 2px dashed #8ea7c7;
      background: #f3f8ff;
      padding: 18px;
      text-align: center;
      border-radius: 12px;
    }
    button {
      border: 0;
      padding: 12px 16px;
      margin: 5px;
      border-radius: 8px;
      color: #12428a;
      background: #dfebff;
      cursor: pointer;
      font: inherit;
    }
    .primary {
      background: #174eb6;
      color: white;
    }
    button:disabled {
      opacity: 0.6;
    }
    .error {
      color: #991b1b;
    }
  `,
})
export class Upload {
  imported = output<History>();
  private http = inject(HttpClient);
  private api = inject(API);
  file?: File;
  busy = signal(false);
  failed = signal(false);
  message = signal('');
  select(files?: FileList | null) {
    if (this.busy()) return;
    const f = files?.[0];
    this.file = undefined;
    this.failed.set(false);
    this.message.set('');
    if (!f) return;
    if (files?.length !== 1 || !/\.(csv|zip)$/i.test(f.name) || !f.size || f.size > 5242880) {
      this.failed.set(true);
      this.message.set('Choose one nonempty CSV or ZIP up to 5 MB.');
    } else this.file = f;
  }
  send() {
    if (!this.file || this.busy()) return;
    const body = new FormData();
    body.append('file', this.file);
    this.busy.set(true);
    this.message.set('');
    this.http
      .post<{ validated: number; history: History }>(this.api + '/files/upload', body, {
        timeout: 30000,
        withCredentials: true,
      })
      .pipe(finalize(() => this.busy.set(false)))
      .subscribe({
        next: (r) => {
          this.file = undefined;
          this.failed.set(false);
          this.imported.emit(r.history);
          this.message.set(r.validated + ' records processed.');
        },
        error: (e) => {
          this.failed.set(true);
          this.message.set(e.error?.message || 'Upload failed. Check the server and retry.');
        },
      });
  }
}
