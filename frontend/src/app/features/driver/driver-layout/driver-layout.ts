import { Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { injectLogOut } from '../../../core/auth/log-out';
import { SessionStore } from '../../../core/auth/session-store';
import { Icon } from '../../../shared/ui/icon/icon';
import { DELIVERIES_URL, ROUND_URL } from '../driver-home';

/** For a phone: the driver at the top, the pages of a van driver at the bottom. */
@Component({
  selector: 'app-driver-layout',
  imports: [Icon, RouterLink, RouterLinkActive, RouterOutlet, TranslocoDirective],
  templateUrl: './driver-layout.html',
  styleUrl: './driver-layout.scss',
  host: { '[class.with-links]': 'hasLinks()' },
})
export class DriverLayout {
  protected readonly session = inject(SessionStore);
  protected readonly logOut = injectLogOut();

  /** The other drivers have only one page. */
  protected readonly hasLinks = computed(() => this.session.driverType() === 'VAN');
  protected readonly links = [
    { url: ROUND_URL, icon: 'truck', label: 'driver.menu.round' },
    { url: DELIVERIES_URL, icon: 'box', label: 'driver.menu.deliveries' },
  ] as const;
}
