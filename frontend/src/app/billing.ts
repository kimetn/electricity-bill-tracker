/** One day of electricity usage. */
export interface Reading {
  date: string;
  kwh: number;
}

/**
 * Calculates estimated billing figures from daily readings.
 * These are estimates, not Con Edison billed amounts.
 */
export function summarize(readings: Reading[], rate: number, budget: number, cycleDays: number) {
  if (readings.some((r) => !Number.isFinite(r.kwh) || r.kwh < 0)) throw new Error('Invalid usage');
  if (![rate, budget, cycleDays].every(Number.isFinite) || cycleDays <= 0 || rate < 0 || budget < 0)
    throw new Error('Invalid billing settings');
  const days = readings.map((r) => ({ ...r, cost: r.kwh * rate }));
  const spent = days.reduce((sum, d) => sum + d.cost, 0);
  // Projection: average daily cost so far, applied to the whole cycle.
  const projected = days.length ? (spent / days.length) * cycleDays : 0;
  return {
    days,
    spent,
    projected,
    remaining: budget - spent,
    allowance: budget / cycleDays,
    overBy: Math.max(0, projected - budget),
    latest: days.at(-1) ?? { date: 'No data', kwh: 0, cost: 0 },
  };
}
