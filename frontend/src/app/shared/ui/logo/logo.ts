import { Component } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';

@Component({
  selector: 'app-logo',
  imports: [TranslocoDirective],
  templateUrl: './logo.html',
  styleUrl: './logo.scss',
})
export class Logo {}
