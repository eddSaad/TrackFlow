import { linkedSignal, Resource, Signal } from '@angular/core';

/**
 * Value of a resource, or the previous one while it loads.
 * The table stays on the page, so the keyboard focus is not lost at each change of filter.
 */
export function latestValue<T>(resource: Resource<T | undefined>): Signal<T | undefined> {
  return linkedSignal<T | undefined, T | undefined>({
    source: () => (resource.hasValue() ? resource.value() : undefined),
    computation: (value, previous) => (value === undefined ? previous?.value : value),
  }).asReadonly();
}
