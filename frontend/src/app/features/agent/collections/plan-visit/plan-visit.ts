import { Component, inject, input, output, signal } from '@angular/core';
import { form, FormRoot } from '@angular/forms/signals';
import { TranslocoDirective } from '@jsverse/transloco';
import { AgentCollectionApi } from '../../../../core/collections/agent-collection-api';
import { Collection } from '../../../../core/collections/collection.models';
import { ChangeRequest } from '../../../../core/http/change-request';
import { Dialog } from '../../../../shared/ui/dialog/dialog';
import { ChangeFailureNotice } from '../../../../shared/ui/notice/change-failure-notice';
import { WorkPage } from '../../../../shared/ui/work-page/work-page';
import { COLLECTION_ERRORS } from '../collection-errors';
import { EMPTY_VISIT, toVisitTime, visitSchema } from '../visit-fields/visit-draft';
import { VisitFields } from '../visit-fields/visit-fields';

/** After a missed visit, the agent calls the sender and plans the last one. */
@Component({
  selector: 'app-plan-visit',
  imports: [ChangeFailureNotice, Dialog, FormRoot, TranslocoDirective, VisitFields],
  providers: [ChangeRequest],
  template: `
    <app-dialog
      *transloco="let t; prefix: 'agent.collections.plan'"
      [heading]="t('title', { name: collection().sender.name })"
      [busy]="change.busy()"
      (closed)="closed.emit()"
    >
      <p class="help">{{ t('last') }}</p>
      <dl class="lines">
        <div class="lines__item">
          <dt>{{ t('phone') }}</dt>
          <dd>
            <span class="phone" dir="ltr">{{ collection().sender.phone }}</span>
          </dd>
        </div>
      </dl>
      <form id="plan-visit" class="fields" [formRoot]="visitForm">
        <app-visit-fields [visit]="visitForm" [now]="now()" />
      </form>
      @if (change.failure(); as failure) {
        <app-change-failure-notice
          dialogError
          [failure]="failure"
          [specific]="errors"
          (reload)="closed.emit(); page.reload()"
        />
      }
      <button
        dialogAction
        class="button"
        type="submit"
        form="plan-visit"
        [disabled]="change.busy()"
      >
        {{ t('save') }}
      </button>
    </app-dialog>
  `,
  styleUrl: '../../../../shared/ui/lines.scss',
  styles: `
    .help {
      margin: 0;
    }

    .phone {
      white-space: nowrap;
    }

    .fields {
      display: flex;
      flex-direction: column;
      gap: 18px;
    }
  `,
})
export class PlanVisit {
  private readonly api = inject(AgentCollectionApi);
  protected readonly page = inject(WorkPage);
  protected readonly change = inject(ChangeRequest);

  readonly collection = input.required<Collection>();
  readonly closed = output();

  protected readonly errors = COLLECTION_ERRORS;
  protected readonly now = signal(new Date());
  private readonly draft = signal(EMPTY_VISIT);
  protected readonly visitForm = form(this.draft, visitSchema(this.now), {
    submission: {
      action: () => this.save(),
      onInvalid: (field) => field().errorSummary()[0]?.fieldTree().focusBoundControl(),
    },
  });

  private async save(): Promise<void> {
    const { id, sender } = this.collection();
    await this.change.send(this.api.planVisit(id, toVisitTime(this.draft())), () => {
      this.closed.emit();
      this.page.succeed({ key: 'agent.collections.plan.done', params: { name: sender.name } });
    });
    this.now.set(new Date());
  }
}
