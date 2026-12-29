import { booleanAttribute, Component, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { DispatchVisit } from '../../../../core/collections/dispatch-collection.models';
import { VisitTimeText } from '../../../../shared/collections/visit-time-text';
import { Selection } from '../../../../shared/parcels/selection';
import { Tick } from '../../../../shared/parcels/tick';
import { Badge } from '../../../../shared/ui/badge/badge';

/** Visits to the homes of the senders, in the order of the backend: the oldest first. */
@Component({
  selector: 'app-visit-table',
  imports: [Badge, Tick, TranslocoDirective, VisitTimeText],
  templateUrl: './visit-table.html',
  styleUrls: ['../../../../shared/ui/table/table.scss', '../collection-table.scss'],
})
export class VisitTable {
  readonly visits = input.required<readonly DispatchVisit[]>();
  readonly selection = input.required<Selection>();
  readonly withDriver = input(false, { transform: booleanAttribute });
}
