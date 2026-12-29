import { Component, inject, input, signal } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { DriverReceipt } from '../../../../core/collections/dispatch-collection.models';
import { LanguageService } from '../../../../core/i18n/language.service';
import { LocalNumberPipe } from '../../../../shared/format/locale-format.pipes';
import { Notice } from '../../../../shared/ui/notice/notice';
import { WorkPage } from '../../../../shared/ui/work-page/work-page';
import { ReceiptProblem, ReceiveFromDriver } from './receive-from-driver';

/** What the drivers bring back to the warehouse, one driver after the other. */
@Component({
  selector: 'app-to-receive',
  imports: [LocalNumberPipe, Notice, ReceiveFromDriver, TranslocoDirective],
  template: `
    <ng-container *transloco="let t; prefix: 'dispatcher.collections.toReceive'">
      <p class="help">{{ t(receipts().length > 0 ? 'help' : 'empty') }}</p>
      @if (problem(); as current) {
        <div class="problem">
          @if (current.refusedParcels.length > 0) {
            <app-notice
              role="alert"
              icon="back"
              tone="warning"
              [heading]="t('refused.title')"
              [text]="t('refused.text')"
            >
              <ul class="numbers">
                @for (number of current.refusedParcels; track number) {
                  <li>
                    <span dir="ltr">{{ number }}</span>
                  </li>
                }
              </ul>
            </app-notice>
          } @else {
            <ng-container *transloco="let all">
              @let value = current.expectedAmount ?? 0 | localNumber: language();
              <app-notice
                role="alert"
                icon="cash"
                tone="warning"
                [heading]="
                  t('amountChanged.title', {
                    driver: current.driver,
                    amount: all('units.mad', { value }),
                  })
                "
                [text]="t('amountChanged.text')"
              />
            </ng-container>
          }
        </div>
      }
      @for (receipt of receipts(); track receipt.driver.id) {
        <app-receive-from-driver
          [receipt]="receipt"
          (started)="problem.set(null)"
          (outdated)="problem.set($event); page.reload()"
        />
      }
    </ng-container>
  `,
  styleUrls: ['../../panel.scss', './to-receive.scss'],
})
export class ToReceive {
  protected readonly page = inject(WorkPage);
  protected readonly language = inject(LanguageService).current;

  readonly receipts = input.required<readonly DriverReceipt[]>();

  /** Kept here: the driver can leave the list when it is loaded again. */
  protected readonly problem = signal<ReceiptProblem | null>(null);
}
