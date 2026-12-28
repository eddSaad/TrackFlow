import { computed, inject, Injectable, signal } from '@angular/core';
import { firstValueFrom, Observable } from 'rxjs';
import { isRegistrationEnded, RegistrationApi } from '../../../core/auth/registration-api';
import { CustomerId } from '../../../core/customers/customer.models';
import { toApiError } from '../../../core/http/api-error';
import { CodeDelay } from '../code-delay';

export const ACTIVATION_STEPS = ['identity', 'contact', 'code', 'password'] as const;
export type ActivationStep = (typeof ACTIVATION_STEPS)[number];

/** Why the activation cannot start with this ID. */
export type IdentityProblem = 'notFound' | 'noEmail';
type RestartReason = 'ended' | 'tooManyTries';

// Limits of the backend for one activation.
const MAX_CODES = 3;
const MAX_WRONG_VALUES = 5;

/**
 * One activation, from the ID to the password. Everything stays in memory: a reload starts again.
 * Its methods throw the errors that the user can correct on the same step.
 */
@Injectable()
export class Activation {
  private readonly api = inject(RegistrationApi);
  private readonly delay = inject(CodeDelay);

  private readonly currentStep = signal<ActivationStep | 'done'>('identity');
  private readonly contact = signal('');
  private readonly sentCodes = signal(0);
  private readonly restart = signal<RestartReason | null>(null);
  private registrationId = '';
  private email = '';
  private wrongValues = 0;

  readonly step = this.currentStep.asReadonly();
  readonly maskedEmail = this.contact.asReadonly();
  /** Why the user is back at the first step. */
  readonly restartReason = this.restart.asReadonly();
  readonly canSendAgain = computed(() => this.sentCodes() < MAX_CODES);

  async start(id: CustomerId): Promise<IdentityProblem | null> {
    const started = await firstValueFrom(this.api.start(id));
    if (!started.customerFound) {
      return 'notFound';
    }
    if (!started.registrationId) {
      return 'noEmail';
    }
    this.registrationId = started.registrationId;
    this.contact.set(started.contactOptions[0].masked);
    this.sentCodes.set(0);
    this.open('contact');
    return null;
  }

  async verifyEmail(email: string): Promise<void> {
    if (await this.send(this.api.verifyEmail(this.registrationId, email))) {
      this.email = email; // the last call needs it again
      this.codeSent();
      this.open('code');
    }
  }

  async verifyCode(code: string): Promise<void> {
    if (await this.send(this.api.verifyCode(this.registrationId, code))) {
      this.open('password');
    }
  }

  /** True when a new code was sent. */
  async sendAgain(): Promise<boolean> {
    const sent = await this.send(this.api.resendCode(this.registrationId));
    if (sent) {
      this.codeSent();
    }
    return sent;
  }

  async complete(password: string): Promise<void> {
    if (await this.send(this.api.complete(this.registrationId, this.email, password))) {
      this.forget();
      this.open('done');
    }
  }

  startAgain(reason: RestartReason | null = null): void {
    this.forget();
    this.restart.set(reason);
    this.open('identity');
  }

  /** False when the activation is over, and the user is back at the first step. */
  private async send(request: Observable<void>): Promise<boolean> {
    try {
      await firstValueFrom(request);
      return true;
    } catch (error) {
      if (isRegistrationEnded(error)) {
        this.startAgain('ended');
        return false;
      }
      // After the last wrong value, the backend refuses everything, but it does not say it at once.
      if (toApiError(error) === 'invalid' && ++this.wrongValues >= MAX_WRONG_VALUES) {
        this.startAgain('tooManyTries');
        return false;
      }
      throw error;
    }
  }

  private codeSent(): void {
    this.sentCodes.update((count) => count + 1);
    this.delay.start();
  }

  private open(step: ActivationStep | 'done'): void {
    this.wrongValues = 0;
    this.currentStep.set(step);
  }

  private forget(): void {
    this.registrationId = '';
    this.email = '';
    this.contact.set('');
  }
}
