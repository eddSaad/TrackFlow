import { Component, inject, signal } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { SessionStore } from '../../../core/auth/session-store';
import { Collection } from '../../../core/collections/collection.models';
import { PageHeader } from '../../../shared/ui/page-header/page-header';
import { agentNetwork } from '../form-sections/agent-network';
import { NoAgencyNotice } from '../own-agency/no-agency-notice';
import { CollectionCreated } from './collection-created/collection-created';
import { CollectionForm } from './collection-form/collection-form';

/** The form, then its result. Each new form is a new component, so it starts empty. */
@Component({
  selector: 'app-new-collection',
  imports: [CollectionCreated, CollectionForm, NoAgencyNotice, PageHeader, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <app-page-header [heading]="t('agent.collections.new')" />
      <main class="page">
        @if (!agencyId()) {
          <app-no-agency-notice />
        } @else if (created(); as collection) {
          <app-collection-created [collection]="collection" (createAnother)="created.set(null)" />
        } @else {
          <app-collection-form [network]="network" (created)="created.set($event)" />
        }
      </main>
    </ng-container>
  `,
})
export class NewCollectionPage {
  protected readonly agencyId = inject(SessionStore).agencyId;
  protected readonly created = signal<Collection | null>(null);
  protected readonly network = agentNetwork();
}
