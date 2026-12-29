import { Component, inject, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { DriverApi } from '../../../core/deliveries/driver-api';
import { ParcelToTake } from '../../../core/deliveries/driver.models';
import { ChangeRequest } from '../../../core/http/change-request';
import { LanguageService } from '../../../core/i18n/language.service';
import { CountedPipe } from '../../../shared/format/counted.pipe';
import { LocalNumberPipe } from '../../../shared/format/locale-format.pipes';
import { ParcelSelection } from '../../../shared/parcels/parcel-selection';
import { Tick } from '../../../shared/parcels/tick';
import { TickAll } from '../../../shared/parcels/tick-all';
import { ChangeFailureNotice } from '../../../shared/ui/notice/change-failure-notice';
import { WorkPage } from '../../../shared/ui/work-page/work-page';
import { BottomAction } from '../bottom-action';
import { CHANGE_ERRORS } from '../driver-errors';

/** The driver ticks the parcels that they put on the vehicle. */
@Component({
  selector: 'app-to-take',
  imports: [
    BottomAction,
    ChangeFailureNotice,
    CountedPipe,
    LocalNumberPipe,
    Tick,
    TickAll,
    TranslocoDirective,
  ],
  providers: [ChangeRequest],
  template: `
    <ng-container *transloco="let t">
      @if (parcels().length === 0) {
        <p class="help">{{ t('driver.deliveries.toTake.empty') }}</p>
      } @else {
        <p class="help">{{ t('driver.deliveries.toTake.help') }}</p>
        <app-tick-all [selection]="selection" />
        <ul class="parcels">
          @for (parcel of parcels(); track parcel.trackingNumber) {
            @let number = parcel.trackingNumber;
            <li class="card">
              <app-tick
                textHidden
                [label]="
                  t('driver.deliveries.toTake.tick', { number, street: parcel.streetAddress })
                "
                [ticked]="selection.isTicked(number)"
                (tickedChange)="selection.tick([number], $event)"
              >
                <span class="parcel">
                  <span class="parcel__number" dir="ltr">{{ number }}</span>
                  <bdi class="parcel__main">{{ parcel.streetAddress }}</bdi>
                  <span class="parcel__more">
                    {{ t('units.kg', { value: parcel.weightKg | localNumber: language() }) }}
                  </span>
                </span>
              </app-tick>
            </li>
          }
        </ul>
        <app-bottom-action>
          @if (selection.missing()) {
            <p class="field__error" role="alert">{{ t('driver.deliveries.toTake.tickOne') }}</p>
          }
          @if (change.failure(); as failure) {
            <app-change-failure-notice
              [failure]="failure"
              [specific]="errors"
              (reload)="change.failure.set(null); page.reload()"
            />
          }
          <button class="button" type="button" [disabled]="change.busy()" (click)="take()">
            @let count = selection.ticked().length;
            {{
              count
                ? t('driver.deliveries.toTake.action', { parcels: (count | counted: 'parcels') })
                : t('driver.deliveries.toTake.actionNone')
            }}
          </button>
        </app-bottom-action>
      }
    </ng-container>
  `,
  styleUrl: '../parcel-cards.scss',
  styles: `
    app-tick {
      display: grid;
      padding: 14px 16px;
    }
  `,
})
export class ToTake {
  private readonly driverApi = inject(DriverApi);
  protected readonly page = inject(WorkPage);
  protected readonly change = inject(ChangeRequest);
  protected readonly language = inject(LanguageService).current;

  readonly parcels = input.required<readonly ParcelToTake[]>();

  protected readonly errors = CHANGE_ERRORS;
  protected readonly selection = new ParcelSelection(this.parcels);

  protected take(): void {
    this.page.clearMessage();
    if (!this.selection.check()) {
      return;
    }
    const numbers = this.selection.ticked();
    void this.change.send(this.driverApi.take(numbers), () => {
      this.selection.tickAll(false);
      this.page.succeed({
        key: 'driver.deliveries.toTake.done',
        params: {},
        parcels: numbers.length,
      });
    });
  }
}
