import { Component, computed, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { Icon } from '../../../../shared/ui/icon/icon';
import { ACTIVATION_STEPS, ActivationStep } from '../activation';

@Component({
  selector: 'app-step-list',
  imports: [Icon, TranslocoDirective],
  template: `
    <ol *transloco="let t; prefix: 'activate.steps'" class="steps" [attr.aria-label]="t('label')">
      @for (step of steps; track step) {
        <li
          class="steps__item"
          [class.steps__item--done]="$index < position()"
          [attr.aria-current]="step === current() ? 'step' : null"
        >
          <span class="steps__mark" aria-hidden="true">
            @if ($index < position()) {
              <app-icon name="check" [size]="16" />
            } @else {
              {{ $index + 1 }}
            }
          </span>
          {{ t(step) }}
        </li>
      }
    </ol>
  `,
  styleUrl: './step-list.scss',
})
export class StepList {
  readonly current = input.required<ActivationStep>();

  protected readonly steps = ACTIVATION_STEPS;
  protected readonly position = computed(() => ACTIVATION_STEPS.indexOf(this.current()));
}
