import { Component, computed, inject, input } from '@angular/core';
import { Router, RouterLink, RouterOutlet } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { SessionStore } from '../../../core/auth/session-store';
import { Icon } from '../icon/icon';
import { IconName } from '../icon/icons';
import { Logo } from '../logo/logo';

export interface WorkspaceLink {
  url: string;
  icon: IconName;
  /** Translation key. */
  label: string;
  isCurrent: (url: string) => boolean;
}

/** Side menu and page area of a logged-in user. */
@Component({
  selector: 'app-workspace-layout',
  imports: [Icon, Logo, RouterLink, RouterOutlet, TranslocoDirective],
  templateUrl: './workspace-layout.html',
  styleUrl: './workspace-layout.scss',
})
export class WorkspaceLayout {
  private readonly router = inject(Router);
  protected readonly session = inject(SessionStore);

  readonly links = input.required<readonly WorkspaceLink[]>();
  /** Translation key of the name of the menu, for screen readers. */
  readonly label = input.required<string>();

  protected readonly currentUrl = computed(
    () => this.router.lastSuccessfulNavigation()?.finalUrl?.toString() ?? '',
  );

  protected logOut(): void {
    this.session.clear();
    void this.router.navigateByUrl('/login');
  }
}
