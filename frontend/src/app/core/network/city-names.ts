import { computed, inject, Injectable } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { valueOf } from '../http/resource';
import { LanguageService } from '../i18n/language.service';
import { NetworkApi } from './network-api';
import { nameOf } from './place-names';

/** Names of the cities in the current language. Provided by a page, for all its components. */
@Injectable()
export class CityNames {
  private readonly networkApi = inject(NetworkApi);
  private readonly language = inject(LanguageService).current;
  private readonly cities = rxResource({ stream: () => this.networkApi.cities() });
  private readonly list = computed(() => valueOf(this.cities) ?? []);

  /** The code itself while the cities are not loaded. */
  of(code: string): string {
    return nameOf(code, this.list(), this.language());
  }
}
