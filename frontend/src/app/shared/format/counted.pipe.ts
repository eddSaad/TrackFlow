import { inject, Pipe, PipeTransform } from '@angular/core';
import { Countable, Counter } from '../../core/i18n/counter';

/** A number with its noun, such as "2 parcels". Not pure, so that it follows the language. */
@Pipe({ name: 'counted', pure: false })
export class CountedPipe implements PipeTransform {
  private readonly counter = inject(Counter);

  transform(value: number, noun: Countable): string {
    return this.counter.count(value, noun);
  }
}
