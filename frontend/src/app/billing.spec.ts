import { summarize } from './billing';
it('rejects invalid inputs', () => {
  for (const x of [Infinity, NaN, -1]) {
    expect(() => summarize([], x, 1, 1)).toThrow();
    expect(() => summarize([{ date: 'a', kwh: x }], 1, 1, 1)).toThrow();
  }
});
