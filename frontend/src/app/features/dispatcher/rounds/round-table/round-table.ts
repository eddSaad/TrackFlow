import { Component, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { AgencyStop } from '../../../../core/transports/transport.models';
import { ReasonBadge } from '../../../../shared/parcels/reason-badge';

/** What a round brings to each agency, and what it picks up there. */
@Component({
  selector: 'app-round-table',
  imports: [ReasonBadge, TranslocoDirective],
  template: `
    <table class="table" *transloco="let t; prefix: 'dispatcher.rounds'">
      <thead>
        <tr>
          <th scope="col">{{ t('agency') }}</th>
          @for (move of moves; track move) {
            <th scope="col">{{ t(move) }}</th>
          }
        </tr>
      </thead>
      <tbody>
        @for (agency of agencies(); track agency.agencyId) {
          <tr>
            <th scope="row">
              <strong>{{ agency.agencyName }}</strong>
            </th>
            @for (move of moves; track move) {
              <td [attr.data-label]="t(move)">
                @if (agency[move].length > 0) {
                  <ul class="parcels">
                    @for (parcel of agency[move]; track parcel.trackingNumber) {
                      <li class="parcels__item">
                        <span class="table__code" dir="ltr">{{ parcel.trackingNumber }}</span>
                        @if (parcel.reason !== 'DELIVERY') {
                          <app-reason-badge [reason]="parcel.reason" />
                        }
                      </li>
                    }
                  </ul>
                } @else {
                  {{ t('nothing') }}
                }
              </td>
            }
          </tr>
        }
      </tbody>
    </table>
  `,
  styleUrls: ['../../../../shared/ui/table/table.scss', './round-table.scss'],
})
export class RoundTable {
  readonly agencies = input.required<readonly AgencyStop[]>();

  protected readonly moves = ['toBring', 'toPickUp'] as const;
}
