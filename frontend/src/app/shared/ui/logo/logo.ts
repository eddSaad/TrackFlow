import { booleanAttribute, Component, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';

@Component({
  selector: 'app-logo',
  imports: [TranslocoDirective],
  templateUrl: './logo.html',
  styleUrl: './logo.scss',
  host: { '[class.compact]': 'compact()' },
})
export class Logo {
  /** Shorter name and smaller text, for the side menu. */
  readonly compact = input(false, { transform: booleanAttribute });
}
