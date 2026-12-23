import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Translation, TranslocoLoader } from '@jsverse/transloco';
import { Observable, retry, shareReplay } from 'rxjs';

const RETRIES = 2;

@Injectable({ providedIn: 'root' })
export class TranslationLoader implements TranslocoLoader {
  private readonly http = inject(HttpClient);
  private readonly files = new Map<string, Observable<Translation>>();

  /** Downloads each file once. After a failure, the next call downloads it again. */
  getTranslation(language: string): Observable<Translation> {
    const known = this.files.get(language);
    if (known) {
      return known;
    }
    const file = this.http
      .get<Translation>(`/i18n/${language}.json`)
      .pipe(retry(RETRIES), shareReplay(1));
    this.files.set(language, file);
    return file;
  }
}
