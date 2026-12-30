import { chartLines } from './scale';

describe('chartLines', () => {
  it.each([
    [1, [1, 2, 3]],
    [3, [2, 4, 6]],
    [22, [8, 16, 24]],
    [30, [15, 30, 45]],
    [148, [50, 100, 150]],
    [2999, [1000, 2000, 3000]],
  ])('gives three round lines above %s', (highest, expected) => {
    expect(chartLines(highest)).toEqual(expected);
  });
});
