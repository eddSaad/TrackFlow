/** The backend refuses a number that is much larger. */
const LAST_PAGE = 1_000_000;

/** The first page is 1, as on the screen. The number in the URL can be typed by hand. */
export function toPageNumber(value: string | undefined): number {
  const page = Number(value);
  return Number.isInteger(page) && page > 0 && page <= LAST_PAGE ? page : 1;
}
