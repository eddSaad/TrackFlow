import { Component, computed, inject, input, ResourceRef } from '@angular/core';
import { FieldTree } from '@angular/forms/signals';
import { TranslocoDirective } from '@jsverse/transloco';
import { apiErrorOf, valueOf } from '../../../../../core/http/resource';
import { LanguageService } from '../../../../../core/i18n/language.service';
import { Agency } from '../../../../../core/network/network.models';
import { toPlaceOptions } from '../../../../../core/network/place-names';
import { DELIVERY_MODES } from '../../../../../core/shipments/shipment.models';
import { Choice, ChoiceField } from '../../../../../shared/ui/choice-field/choice-field';
import { ErrorNotice } from '../../../../../shared/ui/notice/error-notice';
import { SelectField } from '../../../../../shared/ui/select-field/select-field';
import { TextField } from '../../../../../shared/ui/text-field/text-field';
import { FormSection } from '../form-section/form-section';
import { DestinationDraft } from '../shipment-draft';
import { ShipmentNetwork } from '../shipment-network';

/** Region, then its cities, then their active agencies, and how the recipient gets the parcel. */
@Component({
  selector: 'app-destination-section',
  imports: [ChoiceField, ErrorNotice, FormSection, SelectField, TextField, TranslocoDirective],
  templateUrl: './destination-section.html',
  styleUrl: '../../../../../shared/forms/form.scss',
  styles: '.loading { margin: 0; }',
})
export class DestinationSection {
  private readonly language = inject(LanguageService).current;

  readonly destination = input.required<FieldTree<DestinationDraft>>();
  readonly network = input.required<ResourceRef<ShipmentNetwork | undefined>>();
  /** Active agencies of the chosen city. */
  readonly agencies = input.required<ResourceRef<Agency[] | undefined>>();

  protected readonly networkError = computed(() => apiErrorOf(this.network()));
  protected readonly agenciesError = computed(() => apiErrorOf(this.agencies()));

  protected readonly regionOptions = computed(() =>
    toPlaceOptions(valueOf(this.network())?.regions ?? [], this.language()),
  );
  protected readonly cityOptions = computed(() => {
    const region = this.destination().regionCode().value();
    const cities = valueOf(this.network())?.cities ?? [];
    return toPlaceOptions(
      cities.filter((city) => city.regionCode === region),
      this.language(),
    );
  });
  protected readonly agencyOptions = computed(() =>
    (valueOf(this.agencies()) ?? []).map(({ id, name }) => ({ value: id, label: name })),
  );
  protected readonly hasNoAgency = computed(() => valueOf(this.agencies())?.length === 0);

  protected deliveryModeChoices(translate: (key: string) => string): Choice[] {
    return DELIVERY_MODES.map((mode) => ({
      value: mode,
      label: translate(`deliveryModes.${mode}.label`),
      text: translate(`deliveryModes.${mode}.text`),
    }));
  }

  protected forgetCity(): void {
    this.destination().cityCode().reset('');
    this.forgetAgency();
  }

  protected forgetAgency(): void {
    this.destination().agencyId().reset('');
  }
}
