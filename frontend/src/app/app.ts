import { Upload, History, API } from './upload';
import { FormsModule } from '@angular/forms';
import { HttpClient } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { CurrencyPipe, DecimalPipe } from '@angular/common';
import { summarize } from './billing';

/** Dashboard screen. Uses made-up sample data until file upload is built. */
@Component({
  selector: 'tracker-dashboard',
  imports: [FormsModule, Upload, CurrencyPipe, DecimalPipe],
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class App {
  report = signal<ForecastReport | null>(null);
  amount: number | null = null;
  start = '';
  length: number | null = null;
  levels = [50, 75, 90, 100];
  enabled = [true, true, true, true];
  advice = signal<Advice | null>(null);
  saved = signal<number | null>(null);
  problem = signal('');
  estimate(save = false) {
    this.problem.set('');
    this.advice.set(null);
    const request = save
      ? {
          amount: this.amount,
          start: this.start || null,
          length: this.length,
          thresholds: this.levels.filter((_, i) => this.enabled[i]),
        }
      : null;
    this.report.set(null);
    this.http.post<Dashboard>(this.api + '/budget', request, { withCredentials: true }).subscribe({
      next: (r) => {
        this.report.set(r.report);
        this.advice.set(r.advice);
        if (r.budget) {
          this.amount = r.budget.amount;
          this.saved.set(this.amount);
          this.start = r.budget.start || '';
          this.length = r.budget.length;
          this.enabled = this.levels.map((t) => r.budget!.thresholds.includes(t));
        }
      },
      error: () => this.problem.set('Check the server, budget and cycle settings.'),
    });
  }
  history = signal<History | null>(null);
  http = inject(HttpClient);
  api = inject(API);
  inbox = signal<Inbox | null>(null);
  phone = '';
  consent = false;
  warnings = false;
  time = '09:00';
  smsMessage = signal('');
  sms(action = '') {
    const body =
      action === 'save'
        ? { phone: this.phone, time: this.time, consent: this.consent, warningsOnly: this.warnings }
        : action === 'stop'
          ? { consent: false }
          : null;
    this.http
      .post<Inbox>(this.api + '/sms?preview=' + (action === 'preview'), body, {
        withCredentials: true,
      })
      .subscribe({
        next: (r) => {
          this.smsMessage.set(
            action === 'preview' && this.inbox()?.history.length === r.history.length
              ? 'No new preview. Check consent, budget, coverage, warning settings and prior previews.'
              : '',
          );
          this.inbox.set(r);
          this.phone = '';
          this.consent = false;
          this.time = r.time?.slice(0, 5) || '09:00';
          this.warnings = r.warningsOnly;
        },
        error: () => this.smsMessage.set('Check the server, time and US number.'),
      });
  }
  sync = signal<{
    enabled: boolean;
    checked: string;
    failed: number;
    latest: string;
    stale: boolean;
  } | null>(null);
  freshness() {
    this.http
      .get<NonNullable<ReturnType<typeof this.sync>>>(this.api + '/sync', { withCredentials: true })
      .subscribe({ next: (r) => this.sync.set(r), error: () => this.sync.set(null) });
  }
  constructor() {
    this.freshness();
    this.http.get<History>(this.api + '/history', { withCredentials: true }).subscribe({
      next: (r) => {
        if (!this.history() && (r.days.length || r.bills.length)) {
          this.history.set(r);
          this.sms();
          this.estimate();
        }
      },
      error: () => this.problem.set('Check the server, budget and cycle settings.'),
    });
  }
  offline = signal(false);
  readonly budget = 150;
  readonly rate = 0.33; // sample dollars per kWh
  readonly cycleDays = 30;

  private readonly sample = [
    14.2, 15.1, 13.8, 16.4, 18.9, 19.6, 14.7, 13.9, 15.5, 16.1, 17.2, 20.4, 21.1, 15.0, 14.6, 16.8,
    17.5,
  ];

  /** Sample cycle starts Dec 10, 2026. */
  readonly data = summarize(
    this.sample.map((kwh, i) => ({
      date: new Date(2026, 11, 10 + i).toLocaleDateString('en-US', {
        month: 'short',
        day: 'numeric',
      }),
      kwh,
    })),
    this.rate,
    this.budget,
    this.cycleDays,
  );

  private readonly maxKwh = Math.max(...this.sample);

  /** Bar heights as a percentage of the busiest day. */
  readonly charts = [
    {
      title: 'Daily consumption (kWh)',
      bars: this.data.days.map((d) => ({
        label: `${d.date}: ${d.kwh} kWh`,
        height: (d.kwh / this.maxKwh) * 100,
        over: false,
      })),
    },
    {
      title: 'Daily spending (red = above daily allowance)',
      bars: this.data.days.map((d) => ({
        label: `${d.date}: $${d.cost.toFixed(2)}`,
        height: (d.kwh / this.maxKwh) * 100,
        over: d.cost > this.data.allowance,
      })),
    },
  ];
}
interface ForecastReport {
  prediction: null | {
    start: string;
    days: number;
    through: string;
    spent: number;
    projected: number;
    latestCost: number;
    latestUsage: number;
    effective: number;
  };
  trials: { start: string; days: number; estimate: number; error: number }[];
}
interface Advice {
  remaining: number;
  daily: number | null;
  over: number;
  reached: number[];
  unusual: boolean;
}
interface Dashboard {
  report: ForecastReport;
  advice: Advice | null;
  budget: null | {
    amount: number;
    start: string | null;
    length: number | null;
    thresholds: number[];
  };
}
interface Inbox {
  enabled: boolean;
  time: string;
  warningsOnly: boolean;
  history: { created: string; status: string; text: string }[];
}
