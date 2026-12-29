import { Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { injectLogOut } from '../../../core/auth/log-out';
import { SessionStore } from '../../../core/auth/session-store';
import { Icon } from '../../../shared/ui/icon/icon';
import { COLLECTIONS_URL, DELIVERIES_URL, ROUND_URL } from '../driver-home';

const DELIVERIES = { url: DELIVERIES_URL, icon: 'box', label: 'driver.menu.deliveries' } as const;
const COLLECTIONS = {
  url: COLLECTIONS_URL,
  icon: 'pickup',
  label: 'driver.menu.collections',
} as const;
const ROUND = { url: ROUND_URL, icon: 'truck', label: 'driver.menu.round' } as const;

/** An intercity driver has only one page. */
const LINKS = {
  MOTORBIKE: [DELIVERIES, COLLECTIONS],
  VAN: [ROUND, DELIVERIES, COLLECTIONS],
  INTERCITY: [],
};

/** For a phone: the driver at the top, the pages of this type of driver at the bottom. */
@Component({
  selector: 'app-driver-layout',
  imports: [Icon, RouterLink, RouterLinkActive, RouterOutlet, TranslocoDirective],
  templateUrl: './driver-layout.html',
  styleUrl: './driver-layout.scss',
  host: { '[class.with-links]': 'links().length > 0' },
})
export class DriverLayout {
  protected readonly session = inject(SessionStore);
  protected readonly logOut = injectLogOut();

  protected readonly links = computed(() => {
    const type = this.session.driverType();
    return type ? LINKS[type] : [];
  });
}
