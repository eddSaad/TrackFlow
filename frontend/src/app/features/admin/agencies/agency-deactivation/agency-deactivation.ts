import { Component, computed, inject, input, output } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { NetworkApi } from '../../../../core/network/network-api';
import { Agency } from '../../../../core/network/network.models';
import { StaffApi } from '../../../../core/staff/staff-api';
import { Notice } from '../../../../shared/ui/notice/notice';
import { DeactivateDialog } from '../../deactivate-dialog/deactivate-dialog';

/** Asks before deactivating an agency, and warns when agents still work there. */
@Component({
  selector: 'app-agency-deactivation',
  imports: [DeactivateDialog, Notice, RouterLink, TranslocoDirective],
  templateUrl: './agency-deactivation.html',
})
export class AgencyDeactivation {
  private readonly networkApi = inject(NetworkApi);
  private readonly staffApi = inject(StaffApi);

  readonly agency = input.required<Agency>();
  readonly city = input.required<string>();
  readonly deactivated = output();
  readonly closed = output();

  protected readonly request = computed(() =>
    this.networkApi.setAgencyActive(this.agency().id, false),
  );
  protected readonly activeAgents = rxResource({
    params: () => this.agency().id,
    stream: ({ params }) => this.staffApi.countActiveAgents(params),
  });
  /** Undefined while the answer is not known, which is not the same as 0. */
  protected readonly count = computed(() =>
    this.activeAgents.hasValue() ? this.activeAgents.value() : undefined,
  );
}
