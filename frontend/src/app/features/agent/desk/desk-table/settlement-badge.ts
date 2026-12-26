import { Component, computed, inject, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '../../../../core/i18n/language.service';
import { Settlement, SettlementKind, settlementKind } from '../../../../core/shipments/settlement';
import { LocalNumberPipe } from '../../../../shared/format/locale-format.pipes';
import { Badge, BadgeTone } from '../../../../shared/ui/badge/badge';

const TONES: Record<SettlementKind, BadgeTone> = {
  REFUND: 'info',
  RETURN_FEE: 'danger',
  NOTHING: 'neutral',
};

/** What the agent must take or give when the sender comes. */
@Component({
  selector: 'app-settlement-badge',
  imports: [Badge, LocalNumberPipe, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      @let amount = t('units.mad', { value: (settlement().amount | localNumber: language()) });
      <app-badge [tone]="tone()">{{ t('agent.desk.giveBack.' + kind(), { amount }) }}</app-badge>
    </ng-container>
  `,
})
export class SettlementBadge {
  protected readonly language = inject(LanguageService).current;

  readonly settlement = input.required<Settlement>();

  protected readonly kind = computed(() => settlementKind(this.settlement()));
  protected readonly tone = computed(() => TONES[this.kind()]);
}
