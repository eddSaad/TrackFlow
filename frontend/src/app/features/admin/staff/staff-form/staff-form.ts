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
import { ApiError, toApiError } from '../../../../core/http/api-error';
import { untilDestroyed } from '../../../../core/http/until-destroyed';
import { LanguageService } from '../../../../core/i18n/language.service';
import { Agency, City } from '../../../../core/network/network.models';
import { toPlaceOptions } from '../../../../core/network/place-names';
import { ID_TYPES } from '../../../../core/shipments/shipment.models';
import { StaffApi } from '../../../../core/staff/staff-api';
import { DRIVER_TYPES, EMPLOYEE_ROLES, StaffMember } from '../../../../core/staff/staff.models';
import { Choice, ChoiceField } from '../../../../shared/ui/choice-field/choice-field';
import { Dialog } from '../../../../shared/ui/dialog/dialog';
import { ErrorNotice, SpecificErrors } from '../../../../shared/ui/notice/error-notice';
import { Notice } from '../../../../shared/ui/notice/notice';
import { SelectField, SelectOption } from '../../../../shared/ui/select-field/select-field';
import { TextField } from '../../../../shared/ui/text-field/text-field';
import { staffDraftSchema, toNewStaffMember, toStaffDraft, toStaffUpdate } from './staff-draft';

type Translate = (key: string) => string;

/** Adds an employee, or edits the given one. */
@Component({
  selector: 'app-staff-form',
  imports: [
    ChoiceField,
    Dialog,
    ErrorNotice,
    FormRoot,
    Notice,
    SelectField,
    TextField,
    TranslocoDirective,
  ],
  templateUrl: './staff-form.html',
  styleUrl: '../../../../shared/forms/form.scss',
})
export class StaffForm {
  private readonly staffApi = inject(StaffApi);
  private readonly destroyRef = inject(DestroyRef);
  private readonly language = inject(LanguageService).current;

  readonly network = input.required<{ cities: City[]; agencies: Agency[] }>();
  readonly member = input<StaffMember | null>(null);
  readonly saved = output<StaffMember>();
  readonly closed = output();

  protected readonly specificErrors: SpecificErrors = {
    conflict: 'admin.staff.alreadyUsed',
    notFound: 'admin.errors.notFound',
  };
  protected readonly error = signal<ApiError | null>(null);

  private readonly activeAgencies = computed(() =>
    this.network().agencies.filter((agency) => agency.active),
  );
  protected readonly draft = linkedSignal(() =>
    toStaffDraft(this.member(), this.network().agencies),
  );
  /** The agency to replace: the employee still belongs to it, but it was deactivated. */
  protected readonly closedAgency = computed(() => {
    const id = this.member()?.agencyId;
    return this.network().agencies.find((agency) => agency.id === id && !agency.active);
  });
  protected readonly staffForm = form(
    this.draft,
    staffDraftSchema(() => !this.member()),
    {
      submission: {
        action: () => this.save(),
        onInvalid: (field) => field().errorSummary()[0]?.fieldTree().focusBoundControl(),
      },
    },
  );

  protected readonly cityOptions = computed(() =>
    toPlaceOptions(this.network().cities, this.language()),
  );
  protected readonly agencyOptions = computed(() => {
    const city = this.draft().cityCode;
    return this.activeAgencies()
      .filter((agency) => agency.cityCode === city)
      .map((agency): SelectOption => ({ value: agency.id, label: agency.name }));
  });

  protected roleChoices(translate: Translate): Choice[] {
    return EMPLOYEE_ROLES.map((role) => ({
      value: role,
      label: translate(`roles.${role}`),
      text: translate(`admin.staff.roleHints.${role}`),
    }));
  }

  protected driverTypeChoices(translate: Translate): Choice[] {
    return DRIVER_TYPES.map((type) => ({
      value: type,
      label: translate(`driverTypes.${type}.label`),
      text: translate(`driverTypes.${type}.text`),
    }));
  }

  protected idTypeOptions(translate: Translate): SelectOption[] {
    return ID_TYPES.map((type) => ({ value: type, label: translate(`idTypes.${type}`) }));
  }

  private async save(): Promise<void> {
    this.error.set(null);
    const member = this.member();
    const request = member
      ? this.staffApi.update(member.id, toStaffUpdate(this.draft()))
      : this.staffApi.create(toNewStaffMember(this.draft()));
    try {
      const saved = await untilDestroyed(request, this.destroyRef);
      if (saved) {
        this.saved.emit(saved);
      }
    } catch (error) {
      this.error.set(toApiError(error));
    }
  }
}
