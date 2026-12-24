import {
  Component,
  computed,
  DestroyRef,
  inject,
  input,
  linkedSignal,
  output,
  signal,
} from '@angular/core';
import { form, FormRoot } from '@angular/forms/signals';
import { TranslocoDirective } from '@jsverse/transloco';
import { Observable } from 'rxjs';
import { ApiError, toApiError } from '../../../../core/http/api-error';
import { untilDestroyed } from '../../../../core/http/until-destroyed';
import { LanguageService } from '../../../../core/i18n/language.service';
import { toAgencyCode } from '../../../../core/network/agency-code';
import { NetworkApi } from '../../../../core/network/network-api';
import { Agency, City, Region } from '../../../../core/network/network.models';
import { toPlaceOptions } from '../../../../core/network/place-names';
import { Dialog } from '../../../../shared/ui/dialog/dialog';
import { ErrorNotice, SpecificErrors } from '../../../../shared/ui/notice/error-notice';
import { SelectField } from '../../../../shared/ui/select-field/select-field';
import { TextField } from '../../../../shared/ui/text-field/text-field';
import { agencyDraftSchema, toAgencyDraft, toAgencyUpdate } from './agency-draft';

/** Adds an agency, or edits the given one. */
@Component({
  selector: 'app-agency-form',
  imports: [Dialog, ErrorNotice, FormRoot, SelectField, TextField, TranslocoDirective],
  templateUrl: './agency-form.html',
  styleUrl: '../../../../shared/forms/form.scss',
})
export class AgencyForm {
  private readonly networkApi = inject(NetworkApi);
  private readonly destroyRef = inject(DestroyRef);
  private readonly language = inject(LanguageService).current;

  readonly places = input.required<{ regions: Region[]; cities: City[] }>();
  readonly agency = input<Agency | null>(null);
  readonly saved = output<Agency>();
  readonly closed = output();

  protected readonly specificErrors: SpecificErrors = {
    conflict: 'admin.agencies.nameTaken',
    notFound: 'admin.errors.notFound',
  };
  protected readonly error = signal<ApiError | null>(null);

  private readonly draft = linkedSignal(() => toAgencyDraft(this.agency()));
  protected readonly agencyForm = form(
    this.draft,
    agencyDraftSchema(() => !this.agency()),
    {
      submission: {
        action: () => this.save(),
        onInvalid: (field) => field().errorSummary()[0]?.fieldTree().focusBoundControl(),
      },
    },
  );

  protected readonly regionOptions = computed(() =>
    toPlaceOptions(this.places().regions, this.language()),
  );
  protected readonly cityOptions = computed(() => {
    const region = this.draft().regionCode;
    const cities = this.places().cities.filter((city) => city.regionCode === region);
    return toPlaceOptions(cities, this.language());
  });

  private async save(): Promise<void> {
    this.error.set(null);
    try {
      const agency = await untilDestroyed(this.request(), this.destroyRef);
      if (agency) {
        this.saved.emit(agency);
      }
    } catch (error) {
      this.error.set(toApiError(error));
    }
  }

  private request(): Observable<Agency> {
    const agency = this.agency();
    const draft = this.draft();
    const update = toAgencyUpdate(draft);
    if (agency) {
      return this.networkApi.updateAgency(agency.id, update);
    }
    const { cityCode } = draft;
    // The validation of the name guarantees a code.
    const code = toAgencyCode(cityCode, update.name)!;
    return this.networkApi.createAgency({ ...update, cityCode, code });
  }
}
