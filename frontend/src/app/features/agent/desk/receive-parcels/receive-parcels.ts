import { Component, inject, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { ChangeRequest } from '../../../../core/http/change-request';
import { DeskApi } from '../../../../core/transports/desk-api';
import { ArrivingParcel } from '../../../../core/transports/desk.models';
import { CountedPipe } from '../../../../shared/format/counted.pipe';
import { ParcelSelection } from '../../../../shared/parcels/parcel-selection';
import { ChangeFailureNotice } from '../../../../shared/ui/notice/change-failure-notice';
import { WorkPage } from '../../../../shared/ui/work-page/work-page';
import { DeskTable } from '../desk-table/desk-table';

/** The parcels that a van brings to the agency. */
@Component({
  selector: 'app-receive-parcels',
  imports: [ChangeFailureNotice, CountedPipe, DeskTable, TranslocoDirective],
  providers: [ChangeRequest],
  template: `
    <ng-container *transloco="let t; prefix: 'agent.desk.arriving'">
      @if (parcels().length === 0) {
        <p class="help">{{ t('empty') }}</p>
      } @else {
        <p class="help">{{ t('help') }}</p>
        <app-desk-table
          [parcels]="parcels()"
          [columns]="['customer', 'collectionReason', 'state']"
          [selection]="selection"
        />
        <div class="action">
          <button class="button" type="button" [disabled]="change.busy()" (click)="receive()">
            @let count = selection.ticked().length;
            {{ count ? t('receive', { parcels: (count | counted: 'parcels') }) : t('receiveNone') }}
          </button>
          @if (selection.missing()) {
            <p class="field__error action__error" role="alert">{{ t('tickOne') }}</p>
          }
          @if (change.failure(); as failure) {
            <app-change-failure-notice
              [failure]="failure"
              (reload)="change.failure.set(null); page.reload()"
            />
          }
        </div>
      }
    </ng-container>
  `,
  styleUrl: '../action.scss',
})
export class ReceiveParcels {
  private readonly deskApi = inject(DeskApi);
  protected readonly page = inject(WorkPage);
  protected readonly change = inject(ChangeRequest);

  readonly parcels = input.required<ArrivingParcel[]>();

  protected readonly selection = new ParcelSelection(this.parcels);

  protected receive(): void {
    if (!this.selection.check()) {
      return;
    }
    const parcels = this.selection.ticked();
    this.page.clearMessage();
    void this.change.send(this.deskApi.receive(parcels), () => {
      this.selection.tickAll(false);
      this.page.succeed({
        key: 'agent.desk.arriving.done',
        params: {},
        parcels: parcels.length,
      });
    });
  }
}
