import { Component, computed, inject } from '@angular/core';
import { Router, RouterLink, RouterOutlet } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { SessionStore } from '../../../core/auth/session-store';
import { Icon } from '../../../shared/ui/icon/icon';
import { Logo } from '../../../shared/ui/logo/logo';

const NEW_SHIPMENT_URL = '/agent/shipments/new';

@Component({
  selector: 'app-agent-layout',
  imports: [Icon, Logo, RouterLink, RouterOutlet, TranslocoDirective],
  templateUrl: './agent-layout.html',
  styleUrl: './agent-layout.scss',
})
export class AgentLayout {
  private readonly router = inject(Router);
  protected readonly session = inject(SessionStore);

  // The details page belongs to "Find a shipment", so that link is current on every other page.
  protected readonly links = computed(() => {
    const url = this.router.lastSuccessfulNavigation()?.finalUrl?.toString() ?? '';
    const creating = url.startsWith(NEW_SHIPMENT_URL);
    return [
      { url: NEW_SHIPMENT_URL, icon: 'plus', label: 'newShipment', current: creating },
      { url: '/agent/shipments', icon: 'search', label: 'findShipment', current: !creating },
    ] as const;
  });

  protected logOut(): void {
    this.session.clear();
    void this.router.navigateByUrl('/login');
  }
}
