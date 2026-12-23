import { Component, input } from '@angular/core';
import { Icon } from '../icon/icon';
import { IconName } from '../icon/icons';

export type NoticeTone = 'neutral' | 'info' | 'success' | 'warning';

/** Message with an icon, a title and a text. Buttons go in the content. */
@Component({
  selector: 'app-notice',
  imports: [Icon],
  templateUrl: './notice.html',
  styleUrl: './notice.scss',
})
export class Notice {
  readonly icon = input.required<IconName>();
  readonly tone = input.required<NoticeTone>();
  readonly heading = input.required<string>();
  readonly text = input.required<string>();
}
