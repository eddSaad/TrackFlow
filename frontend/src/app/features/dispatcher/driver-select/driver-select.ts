import { booleanAttribute, Component, computed, input, ResourceRef } from '@angular/core';
import { FieldTree } from '@angular/forms/signals';
import { TranslocoDirective } from '@jsverse/transloco';
import { apiErrorOf, valueOf } from '../../../core/http/resource';
import { Driver, DriverType } from '../../../core/staff/staff.models';
import { ErrorNotice } from '../../../shared/ui/notice/error-notice';
import { Notice } from '../../../shared/ui/notice/notice';
import { SelectField, SelectOption } from '../../../shared/ui/select-field/select-field';

/** Choice of a driver of the city, or why there is none. */
@Component({
  selector: 'app-driver-select',
  imports: [ErrorNotice, Notice, SelectField, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      @if (error(); as apiError) {
        <app-error-notice [error]="apiError">
          <button class="button button--secondary" type="button" (click)="drivers().reload()">
            {{ t('dispatcher.driver.retry') }}
          </button>
        </app-error-notice>
      } @else if (loaded(); as list) {
        @if (list.length > 0) {
          <app-select-field
            [inputId]="inputId()"
            [label]="label()"
            [placeholder]="t('dispatcher.driver.choose')"
            [field]="field()"
            [options]="options(list, t)"
          />
        } @else {
          <app-notice
            icon="user"
            tone="warning"
            [heading]="t('dispatcher.driver.none.title')"
            [text]="t('dispatcher.driver.none.text')"
          />
        }
      } @else {
        <p role="status">{{ t('dispatcher.driver.loading') }}</p>
      }
    </ng-container>
  `,
})
export class DriverSelect {
  readonly inputId = input.required<string>();
  readonly label = input.required<string>();
  readonly field = input.required<FieldTree<string>>();
  readonly drivers = input.required<ResourceRef<Driver[] | undefined>>();

  /** For drivers of several types: the type is beside the name. */
  readonly withType = input(false, { transform: booleanAttribute });
  /** Types that cannot be chosen now. The page explains why. */
  readonly disabledTypes = input<readonly DriverType[]>([]);

  protected readonly error = computed(() => apiErrorOf(this.drivers()));
  protected readonly loaded = computed(() => valueOf(this.drivers()));

  protected options(
    drivers: readonly Driver[],
    t: (key: string, params?: object) => string,
  ): SelectOption[] {
    return drivers.map(({ id, firstName, lastName, driverType }) => {
      const name = `${firstName} ${lastName}`;
      const type = t(`driverTypes.${driverType}.label`);
      return {
        value: id,
        label: this.withType() ? t('dispatcher.driver.withType', { name, type }) : name,
        disabled: this.disabledTypes().includes(driverType),
      };
    });
  }
}
