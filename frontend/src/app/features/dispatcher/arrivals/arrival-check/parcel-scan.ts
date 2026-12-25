import { Component, input, signal } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { ParcelSelection } from '../../../../shared/parcels/parcel-selection';

/** Ticks a parcel by its number. A scanner types the number, then Enter, so the focus never leaves the field. */
@Component({
  selector: 'app-parcel-scan',
  imports: [TranslocoDirective],
  template: `
    <div class="field" *transloco="let t; prefix: 'dispatcher.arrivals.scan'">
      <label [for]="inputId()">{{ t('label') }}</label>
      <input
        #field
        class="field__input scan"
        type="text"
        dir="ltr"
        autocomplete="off"
        autocapitalize="characters"
        [id]="inputId()"
        [attr.aria-describedby]="inputId() + '-hint'"
        (keydown.enter)="scan(field)"
      />
      <span class="field__hint" [id]="inputId() + '-hint'">{{ t('hint') }}</span>
      <p class="result" role="status">
        @let number = ticked();
        @if (selection().isTicked(number)) {
          {{ t('ticked', { number }) }}
        }
      </p>
      @if (unknown(); as number) {
        <p class="field__error" role="alert">{{ t('unknown', { number }) }}</p>
      }
    </div>
  `,
  styles: `
    .field {
      max-inline-size: 460px;
    }

    .scan {
      font-family: var(--font-mono);
      font-weight: 600;
    }

    .result {
      margin: 0;
      color: var(--color-success);
      font-size: 15px;
    }

    .result:empty {
      position: absolute;
    }
  `,
})
export class ParcelScan {
  readonly inputId = input.required<string>();
  readonly selection = input.required<ParcelSelection>();

  protected readonly ticked = signal('');
  protected readonly unknown = signal('');

  protected scan(field: HTMLInputElement): void {
    const number = field.value.trim().toUpperCase();
    if (!number) {
      return;
    }
    const known = this.selection().has(number);
    if (known) {
      this.selection().tick([number], true);
    }
    this.ticked.set(known ? number : '');
    this.unknown.set(known ? '' : number);
    field.value = '';
  }
}
