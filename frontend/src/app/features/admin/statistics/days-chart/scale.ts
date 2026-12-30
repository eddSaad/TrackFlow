const LINES = 3;
const ROUND_STEPS = [1, 1.5, 2, 3, 4, 5, 6, 8, 10];

/** Values of the horizontal lines, from the lowest. The last one is above the highest number. */
export function chartLines(highest: number): number[] {
  const smallestStep = Math.floor(highest / LINES) + 1;
  const power = 10 ** Math.floor(Math.log10(smallestStep));
  const step = ROUND_STEPS.find((round) => round * power >= smallestStep)! * power;
  return Array.from({ length: LINES }, (_, index) => step * (index + 1));
}
