import { Component } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { Notice } from '../../../shared/ui/notice/notice';

/** For an agent whose account has no agency: there is nothing to do on the page. */
@Component({
  selector: 'app-no-agency-notice',
  imports: [Notice, TranslocoDirective],
  template: `
    <app-notice
      *transloco="let t; prefix: 'agent.noAgency'"
      icon="alert"
      tone="warning"
      [heading]="t('title')"
      [text]="t('text')"
    />
  `,
})
export class NoAgencyNotice {}
