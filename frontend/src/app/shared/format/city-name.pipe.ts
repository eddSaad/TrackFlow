import { Pipe, PipeTransform } from '@angular/core';
import { Language } from '../../core/i18n/language.service';
import { City } from '../../core/network/network.models';
import { nameOf } from '../../core/network/place-names';

/** Name of a city from its code, or the code itself while the cities are not loaded. */
@Pipe({ name: 'cityName' })
export class CityNamePipe implements PipeTransform {
  transform(code: string, cities: readonly City[], language: Language): string {
    return nameOf(code, cities, language);
  }
}
