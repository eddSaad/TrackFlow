import { Injectable } from '@angular/core';
import { Message } from '../../shared/ui/success-message/success-message';

/** What the driver has just done on the page of a parcel. The list of deliveries says it, once. */
@Injectable({ providedIn: 'root' })
export class LastDelivery {
  private message: Message | null = null;

  keep(message: Message): void {
    this.message = message;
  }

  take(): Message | null {
    const message = this.message;
    this.message = null;
    return message;
  }
}
