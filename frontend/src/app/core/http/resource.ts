import { Resource } from '@angular/core';
import { ApiError, toApiError } from './api-error';

/** Value of a resource, or undefined after an error: reading it directly would throw. */
export function valueOf<T>(resource: Resource<T | undefined>): T | undefined {
  return resource.hasValue() ? resource.value() : undefined;
}

export function apiErrorOf(resource: Resource<unknown>): ApiError | null {
  const error = resource.error();
  return error ? toApiError(error) : null;
}
