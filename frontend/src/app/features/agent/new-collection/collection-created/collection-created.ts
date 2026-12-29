import { Component, input, output } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { Collection } from '../../../../core/collections/collection.models';
import { VisitTimeText } from '../../../../shared/collections/visit-time-text';
import { FocusOnShow } from '../../../../shared/focus-on-show';
import { Icon } from '../../../../shared/ui/icon/icon';

@Component({
  selector: 'app-collection-created',
  imports: [FocusOnShow, Icon, RouterLink, TranslocoDirective, VisitTimeText],
  template: `
    <section class="card created" *transloco="let t">
      <div class="created__header" role="status">
        <span class="created__icon"><app-icon name="check" [size]="28" /></span>
        <h2 class="created__title" appFocusOnShow>{{ t('agent.collections.created.title') }}</h2>
      </div>
      <dl class="lines">
        <div class="lines__item">
          <dt>{{ t('collections.columns.sender') }}</dt>
          <dd>
            <bdi>{{ collection().sender.name }}</bdi>
          </dd>
        </div>
        <div class="lines__item">
          <dt>{{ t('collections.columns.address') }}</dt>
          <dd>
            <bdi>{{ collection().collectionAddress }}</bdi>
          </dd>
        </div>
        <div class="lines__item">
          <dt>{{ t('collections.columns.visit') }}</dt>
          <dd><app-visit-time-text [visit]="collection()" /></dd>
        </div>
      </dl>
      <p class="created__text">{{ t('agent.collections.created.number') }}</p>
      <div class="created__actions">
        <a class="button" routerLink="/agent/collections">
          {{ t('agent.collections.created.list') }}
        </a>
        <button class="button button--secondary" type="button" (click)="createAnother.emit()">
          {{ t('agent.collections.created.another') }}
        </button>
      </div>
    </section>
  `,
  styleUrls: ['../../../../shared/ui/lines.scss', './collection-created.scss'],
})
export class CollectionCreated {
  readonly collection = input.required<Collection>();
  readonly createAnother = output();
}
