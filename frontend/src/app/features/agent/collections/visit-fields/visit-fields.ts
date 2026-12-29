import { Component, computed, inject, input } from '@angular/core';
import { FieldTree } from '@angular/forms/signals';
import { TranslocoDirective } from '@jsverse/transloco';
import { HALF_DAYS } from '../../../../core/collections/collection.models';
import { halfDaysOf, visitDays } from '../../../../core/collections/visit-days';
import { LanguageService } from '../../../../core/i18n/language.service';
import { LocalDayPipe } from '../../../../shared/format/locale-format.pipes';
import { ChoiceField } from '../../../../shared/ui/choice-field/choice-field';
import { SelectField } from '../../../../shared/ui/select-field/select-field';
import { VisitDraft } from './visit-draft';

/** Day of a visit, then its half-day. What is already over is not offered. */
@Component({
  selector: 'app-visit-fields',
  imports: [ChoiceField, SelectField, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <app-select-field
        inputId="visit-day"
        [label]="t('agent.collections.form.day')"
        [placeholder]="t('agent.create.choose')"
        [options]="dayOptions()"
        [field]="visit().day"
        (change)="forgetHalfDay()"
      />
      <app-choice-field
        inputId="half-day"
        [label]="t('agent.collections.form.halfDay')"
        [choices]="halfDayChoices(t)"
        [field]="visit().halfDay"
      />
    </ng-container>
  `,
  styles: ':host { display: contents; }',
})
export class VisitFields {
  private readonly language = inject(LanguageService).current;
  private readonly localDay = new LocalDayPipe();

  readonly visit = input.required<FieldTree<VisitDraft>>();
  readonly now = input.required<Date>();

  protected readonly dayOptions = computed(() =>
    visitDays(this.now()).map((day) => ({
      value: day,
      label: this.localDay.transform(day, this.language(), 'long'),
    })),
  );
  private readonly halfDays = computed(() => {
    const { day } = this.visit()().value();
    return day ? halfDaysOf(day, this.now()) : HALF_DAYS;
  });

  protected halfDayChoices(t: (key: string) => string) {
    return this.halfDays().map((halfDay) => ({
      value: halfDay,
      label: t(`collections.halfDays.${halfDay}.label`),
      text: t(`collections.halfDays.${halfDay}.hours`),
    }));
  }

  /** The morning can be over today, but not on the day chosen before. */
  protected forgetHalfDay(): void {
    const { halfDay } = this.visit()().value();
    if (halfDay && !this.halfDays().includes(halfDay)) {
      this.visit().halfDay().reset('');
    }
  }
}
