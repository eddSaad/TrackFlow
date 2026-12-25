import { Component } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { injectLogOut } from '../../core/auth/log-out';
import { Notice } from '../../shared/ui/notice/notice';
import { PageHeader } from '../../shared/ui/page-header/page-header';

/** For a driver whose token does not say what they drive. */
@Component({
  selector: 'app-log-in-again',
  imports: [Notice, PageHeader, TranslocoDirective],
  template: `
    <ng-container *transloco="let t; prefix: 'driver.noType'">
      <app-page-header [heading]="t('heading')" />
      <main class="page">
        <app-notice icon="user" tone="warning" [heading]="t('title')" [text]="t('text')">
          <button class="button" type="button" (click)="logOut()">{{ t('action') }}</button>
        </app-notice>
      </main>
    </ng-container>
  `,
})
export class LogInAgain {
  protected readonly logOut = injectLogOut();
}
