import { Component } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { Notice } from '../../../shared/ui/notice/notice';

@Component({
  selector: 'app-no-transport',
  imports: [Notice, TranslocoDirective],
  template: `
    <app-notice
      *transloco="let t; prefix: 'driver.noTransport'"
      icon="truck"
      tone="info"
      [heading]="t('title')"
      [text]="t('text')"
    />
  `,
})
export class NoTransport {}
