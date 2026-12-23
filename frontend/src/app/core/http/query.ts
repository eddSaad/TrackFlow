type QueryValue = string | number | boolean;

/** Query parameters without the empty ones: the backend would read "city=" as a city. */
export function toQuery(values: Record<string, QueryValue | null>): Record<string, QueryValue> {
  return Object.fromEntries(
    Object.entries(values).filter(
      (entry): entry is [string, QueryValue] => entry[1] !== null && entry[1] !== '',
    ),
  );
}
