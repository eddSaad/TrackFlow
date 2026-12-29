import { booleanAttribute, Component, input, output } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { Collection } from '../../../../core/collections/collection.models';
import { VisitTimeText } from '../../../../shared/collections/visit-time-text';
import { CollectionStateText } from './collection-state';

/** Requests of one tab. The page decides what the agent can do with them. */
@Component({
  selector: 'app-collection-table',
  imports: [CollectionStateText, TranslocoDirective, VisitTimeText],
  templateUrl: './collection-table.html',
  styleUrls: ['../../../../shared/ui/table/table.scss', './collection-table.scss'],
})
export class CollectionTable {
  readonly collections = input.required<readonly Collection[]>();
  readonly canCancel = input(false, { transform: booleanAttribute });
  readonly canPlan = input(false, { transform: booleanAttribute });
  readonly canceled = output<Collection>();
  readonly planned = output<Collection>();
}
