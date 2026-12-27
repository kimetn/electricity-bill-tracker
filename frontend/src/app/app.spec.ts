import { summarize } from './billing';

describe('summarize', () => {
  const readings = [{ date: 'a', kwh: 10 }, { date: 'b', kwh: 20 }];

  it('calculates spend, remaining and projection', () => {
    const result = summarize(readings, 0.5, 100, 10);
    expect(result.spent).toBe(15);
    expect(result.remaining).toBe(85);
    expect(result.projected).toBe(75);
    expect(result.overBy).toBe(0);
  });

  it('flags an over-budget projection', () => {
    expect(summarize(readings, 0.5, 50, 10).overBy).toBe(25);
  });

  it('handles no readings', () => {
    expect(summarize([], 0.5, 50, 10).projected).toBe(0);
  });
});
