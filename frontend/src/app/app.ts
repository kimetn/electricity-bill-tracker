import { Upload, History, API } from './upload';
import { HttpClient } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { CurrencyPipe, DecimalPipe } from '@angular/common';
import { summarize } from './billing';

/** Dashboard screen. Uses made-up sample data until file upload is built. */
@Component({
  selector: 'app-root',
  imports: [Upload, CurrencyPipe, DecimalPipe],
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class App {
  report = signal<ForecastReport | null>(null);
  estimate() {
    this.report.set(null);
    this.http
      .post<ForecastReport>(this.api + '/forecast', null, { withCredentials: true })
      .subscribe({
        next: (r) => this.report.set(r),
        error: () => this.offline.set(true),
      });
  }
  history = signal<History | null>(null);
  http = inject(HttpClient);
  api = inject(API);
  constructor() {
    this.http.get<History>(this.api + '/history', { withCredentials: true }).subscribe({
      next: (r) => {
        if (!this.history() && (r.days.length || r.bills.length)) {
          this.history.set(r);
          this.estimate();
        }
      },
      error: () => this.offline.set(true),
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
