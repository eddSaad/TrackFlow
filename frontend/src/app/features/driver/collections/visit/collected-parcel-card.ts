import { Component, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { Collected } from '../../../../core/collections/driver-collection.models';
import { LanguageService } from '../../../../core/i18n/language.service';
import { FocusOnShow } from '../../../../shared/focus-on-show';
import { LocalNumberPipe } from '../../../../shared/format/locale-format.pipes';
import { Icon } from '../../../../shared/ui/icon/icon';
import { BottomAction } from '../../bottom-action';
import { COLLECTIONS_URL } from '../../driver-home';

/** The number to write on the parcel, and what the driver must bring back. */
@Component({
  selector: 'app-collected-parcel-card',
  imports: [BottomAction, FocusOnShow, Icon, LocalNumberPipe, RouterLink, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <section class="card collected">
        <h2 class="collected__title" appFocusOnShow>
          <app-icon name="check" [size]="28" />
          {{ t('driver.collections.collected.title') }}
        </h2>
        <p class="collected__text">{{ t('driver.collections.collected.number') }}</p>
        <strong class="collected__number" dir="ltr">{{ parcel().trackingNumber }}</strong>
        <p class="collected__cash">
          <app-icon name="cash" />
          @let amount = t('units.mad', { value: parcel().price.total | localNumber: language() });
          {{ t('driver.collections.collected.received', { amount }) }}
        </p>
        <p class="collected__text">{{ t('driver.collections.collected.next') }}</p>
      </section>
      <app-bottom-action>
        <a class="button" replaceUrl [routerLink]="listUrl">{{ t('driver.collections.title') }}</a>
      </app-bottom-action>
    </ng-container>
  `,
  styleUrl: './collected-parcel-card.scss',
})
export class CollectedParcelCard {
  protected readonly language = inject(LanguageService).current;
  protected readonly listUrl = COLLECTIONS_URL;

  readonly parcel = input.required<Collected>();
}
