import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { Collection } from '../../../../core/collections/collection.models';
import { Badge } from '../../../../shared/ui/badge/badge';

/** Where a request is, in the words of the agent. */
@Component({
  selector: 'app-collection-state',
  imports: [Badge, RouterLink, TranslocoDirective],
  template: `
    <ng-container *transloco="let t; prefix: 'agent.collections'">
      @let current = collection();
      @switch (current.state) {
        @case ('PLANNED') {
          @if (current.driverName; as name) {
            <app-badge tone="info">{{ t('states.withDriver', { name }) }}</app-badge>
          } @else {
            <app-badge tone="neutral">{{ t('states.noDriver') }}</app-badge>
          }
        }
        @case ('TO_CALL_AGAIN') {
          <app-badge tone="warning">{{ t('states.callSender') }}</app-badge>
        }
        @case ('COLLECTED') {
          <app-badge tone="success">{{ t('states.collected') }}</app-badge>
          <a class="number" dir="ltr" [routerLink]="['/agent/shipments', current.trackingNumber]">
            {{ current.trackingNumber }}
          </a>
        }
        @case ('CLOSED') {
          {{ t('closed.' + current.closingReason) }}
        }
      }
    </ng-container>
  `,
  styles: `
    :host {
      display: flex;
      flex-direction: column;
      align-items: flex-start;
      gap: 4px;
    }

    app-badge {
      white-space: normal;
    }

    .number {
      display: inline-flex;
      align-items: center;
      min-block-size: 44px;
      font-family: var(--font-mono);
      font-size: 14px;
      font-weight: 600;
    }
  `,
})
export class CollectionStateText {
  readonly collection = input.required<Collection>();
}
