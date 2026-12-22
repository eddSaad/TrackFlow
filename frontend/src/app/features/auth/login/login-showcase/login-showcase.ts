import { Component } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { Logo } from '../../../../shared/ui/logo/logo';

@Component({
  selector: 'app-login-showcase',
  imports: [Logo, TranslocoDirective],
  templateUrl: './login-showcase.html',
  styleUrl: './login-showcase.scss',
})
export class LoginShowcase {}
