import { Component, computed, inject, input, linkedSignal } from '@angular/core';
import { form, FormRoot, required, schema } from '@angular/forms/signals';
import { TranslocoDirective } from '@jsverse/transloco';
import { ChangeRequest } from '../../../../core/http/change-request';
import { DeskApi } from '../../../../core/transports/desk-api';
import { DeskParcel, DeskRound } from '../../../../core/transports/desk.models';
import { CountedPipe } from '../../../../shared/format/counted.pipe';
import { ParcelSelection } from '../../../../shared/parcels/parcel-selection';
import { ChangeFailureNotice } from '../../../../shared/ui/notice/change-failure-notice';
import { SpecificErrors } from '../../../../shared/ui/notice/error-notice';
import { Notice } from '../../../../shared/ui/notice/notice';
import { SelectField } from '../../../../shared/ui/select-field/select-field';
import { WorkPage } from '../../../../shared/ui/work-page/work-page';
import { DeskTable } from '../desk-table/desk-table';

const sendSchema = schema<{ roundId: string }>((path) => required(path.roundId));

/** The parcels that leave the agency with a van. */
@Component({
  selector: 'app-send-parcels',
  imports: [
    ChangeFailureNotice,
    CountedPipe,
    DeskTable,
    FormRoot,
    Notice,
    SelectField,
    TranslocoDirective,
  ],
  providers: [ChangeRequest],
  templateUrl: './send-parcels.html',
  styleUrl: '../action.scss',
})
export class SendParcels {
  private readonly deskApi = inject(DeskApi);
  protected readonly page = inject(WorkPage);
  protected readonly change = inject(ChangeRequest);

  readonly parcels = input.required<DeskParcel[]>();
  readonly rounds = input.required<DeskRound[]>();

  protected readonly specificErrors: SpecificErrors = {
    conflict: 'agent.desk.toSend.roundBack',
    notFound: 'agent.desk.toSend.roundBack',
  };
  protected readonly selection = new ParcelSelection(this.parcels);

  private readonly model = linkedSignal<DeskRound[], { roundId: string }>({
    source: this.rounds,
    computation: (rounds, previous) => {
      const chosen = rounds.find(({ id }) => id === previous?.value.roundId);
      const only = rounds.length === 1 ? rounds[0] : undefined;
      return { roundId: (chosen ?? only)?.id ?? '' };
    },
  });
  protected readonly sendForm = form(this.model, sendSchema, {
    submission: {
      action: () => this.give(),
      onInvalid: (field) => field.roundId().focusBoundControl(),
    },
  });
  protected readonly roundOptions = computed(() =>
    this.rounds().map(({ id, time, driverName }) => ({
      value: id,
      label: `${time} · ${driverName}`,
    })),
  );

  private async give(): Promise<void> {
    if (!this.selection.check()) {
      return;
    }
    const parcels = this.selection.ticked();
    const round = this.rounds().find(({ id }) => id === this.model().roundId)!;
    this.page.clearMessage();
    await this.change.send(this.deskApi.give(round.id, parcels), () => {
      this.selection.tickAll(false);
      this.page.succeed({
        key: 'agent.desk.toSend.done',
        params: { driver: round.driverName },
        parcels: parcels.length,
      });
    });
  }
}
