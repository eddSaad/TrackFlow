import { Component, computed, input, ResourceRef } from '@angular/core';
import { FieldTree } from '@angular/forms/signals';
import { TranslocoDirective } from '@jsverse/transloco';
import { apiErrorOf, valueOf } from '../../../core/http/resource';
import { Driver } from '../../../core/staff/staff.models';
import { ErrorNotice } from '../../../shared/ui/notice/error-notice';
import { Notice } from '../../../shared/ui/notice/notice';
import { SelectField } from '../../../shared/ui/select-field/select-field';

/** Choice of a driver of the city, or why there is none. */
@Component({
  selector: 'app-driver-select',
  imports: [ErrorNotice, Notice, SelectField, TranslocoDirective],
  template: `
    <ng-container *transloco="let t; prefix: 'dispatcher.driver'">
      @if (error(); as apiError) {
        <app-error-notice [error]="apiError">
          <button class="button button--secondary" type="button" (click)="drivers().reload()">
            {{ t('retry') }}
          </button>
        </app-error-notice>
      } @else if (options(); as list) {
        @if (list.length > 0) {
          <app-select-field
            [inputId]="inputId()"
            [label]="label()"
            [placeholder]="t('choose')"
            [field]="field()"
            [options]="list"
          />
        } @else {
          <app-notice
            icon="user"
            tone="warning"
            [heading]="t('none.title')"
            [text]="t('none.text')"
          />
        }
      } @else {
        <p role="status">{{ t('loading') }}</p>
      }
    </ng-container>
  `,
})
export class DriverSelect {
  readonly inputId = input.required<string>();
  readonly label = input.required<string>();
  readonly field = input.required<FieldTree<string>>();
  readonly drivers = input.required<ResourceRef<Driver[] | undefined>>();

  protected readonly error = computed(() => apiErrorOf(this.drivers()));
  protected readonly options = computed(() =>
    valueOf(this.drivers())?.map(({ id, firstName, lastName }) => ({
      value: id,
      label: `${firstName} ${lastName}`,
    })),
  );
}
