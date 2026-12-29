import { Component, computed, inject, signal } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { SessionStore } from '../../../core/auth/session-store';
import { valueOf } from '../../../core/http/resource';
import { CreationResult } from '../../../core/shipments/shipment.models';
import { PageHeader } from '../../../shared/ui/page-header/page-header';
import { agentNetwork } from '../form-sections/agent-network';
import { NoAgencyNotice } from '../own-agency/no-agency-notice';
import { ShipmentCreated } from './shipment-created/shipment-created';
import { ShipmentForm } from './shipment-form/shipment-form';

/** The form, then its result. Each new form is a new component, so it starts empty. */
@Component({
  selector: 'app-new-shipment',
  imports: [NoAgencyNotice, PageHeader, ShipmentCreated, ShipmentForm, TranslocoDirective],
  templateUrl: './new-shipment.html',
})
export class NewShipmentPage {
  protected readonly agencyId = inject(SessionStore).agencyId;
  protected readonly result = signal<CreationResult | null>(null);

  protected readonly network = agentNetwork();
  protected readonly cities = computed(() => valueOf(this.network)?.cities ?? []);
}
