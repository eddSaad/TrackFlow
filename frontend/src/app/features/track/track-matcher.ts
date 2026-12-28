import { UrlMatchResult, UrlSegment } from '@angular/router';

/** One route for /track and /track/:trackingNumber, so that a search keeps the page and the focus. */
export function trackMatcher(segments: UrlSegment[]): UrlMatchResult | null {
  const [first, trackingNumber, ...others] = segments;
  if (first?.path !== 'track' || others.length > 0) {
    return null;
  }
  return { consumed: segments, posParams: trackingNumber ? { trackingNumber } : {} };
}
