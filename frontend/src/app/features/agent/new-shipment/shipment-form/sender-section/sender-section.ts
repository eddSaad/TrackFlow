import { Component, DestroyRef, inject, input, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FieldTree } from '@angular/forms/signals';
import { TranslocoDirective } from '@jsverse/transloco';
import { finalize, Subscription } from 'rxjs';
import { CustomerApi } from '../../../../../core/customers/customer-api';
import { Customer } from '../../../../../core/customers/customer.models';
import { ApiError, toApiError } from '../../../../../core/http/api-error';
import { ID_TYPES } from '../../../../../core/shipments/shipment.models';
import { ErrorNotice } from '../../../../../shared/ui/notice/error-notice';
import { Notice } from '../../../../../shared/ui/notice/notice';
import { SelectField, SelectOption } from '../../../../../shared/ui/select-field/select-field';
import { TextField } from '../../../../../shared/ui/text-field/text-field';
import { FormSection } from '../form-section/form-section';
import { EMPTY_SENDER, SenderDraft } from '../shipment-draft';

/** Finds the sender with an ID, then asks only for what is missing. */
@Component({
  selector: 'app-sender-section',
  imports: [ErrorNotice, FormSection, Notice, SelectField, TextField, TranslocoDirective],
  templateUrl: './sender-section.html',
  styleUrls: ['../../../../../shared/forms/form.scss', './sender-section.scss'],
})
export class SenderSection {
  private readonly customerApi = inject(CustomerApi);
  private readonly destroyRef = inject(DestroyRef);
  private pendingSearch = Subscription.EMPTY;

  readonly sender = input.required<FieldTree<SenderDraft>>();

  protected readonly searching = signal(false);
  protected readonly error = signal<ApiError | null>(null);
  protected readonly hasSavedEmail = signal(false);

  protected idTypeOptions(translate: (key: string) => string): SelectOption[] {
    return ID_TYPES.map((type) => ({ value: type, label: translate(`idTypes.${type}`) }));
  }

  /** The customer belongs to the ID that was searched, never to the one being typed. */
  protected forgetCustomer(): void {
    this.pendingSearch.unsubscribe();
    this.error.set(null);
    this.fill({});
  }

  protected search(): void {
    const { idType, idNumber } = this.sender()().value();
    const idField = this.sender().idNumber();
    if (idField.invalid()) {
      idField.markAsTouched();
      idField.focusBoundControl();
      return;
    }
    this.pendingSearch.unsubscribe();
    this.searching.set(true);
    this.error.set(null);
    this.pendingSearch = this.customerApi
      .search({ idType, idNumber: idNumber.trim() })
      .pipe(
        finalize(() => this.searching.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (customer) => this.showResult(customer),
        error: (error: unknown) => this.error.set(toApiError(error)),
      });
  }

  private showResult(customer: Customer | null): void {
    this.hasSavedEmail.set(!!customer?.email);
    if (customer) {
      const { firstName, lastName, phone, email } = customer;
      this.fill({ customer: 'known', firstName, lastName, phone, email: email ?? '' });
    } else if (this.sender()().value().customer !== 'new') {
      // Searched twice, a new customer keeps what the agent already typed.
      this.fill({ customer: 'new' });
    }
  }

  private fill(found: Partial<SenderDraft>): void {
    const { idType, idNumber } = this.sender()().value();
    this.sender()().reset({ ...EMPTY_SENDER, idType, idNumber, ...found });
  }
}
