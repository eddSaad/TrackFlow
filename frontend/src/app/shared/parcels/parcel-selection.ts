import { computed, Signal, signal } from '@angular/core';

/** The ticked parcels of a list. A parcel that leaves the list is no longer ticked. */
export class ParcelSelection {
  /** Parcels whose tick is not the one they had at first. */
  private readonly changed = signal<ReadonlySet<string>>(new Set());
  private readonly refused = signal(false);

  private readonly numbers = computed(() =>
    this.parcels().map(({ trackingNumber }) => trackingNumber),
  );

  readonly ticked = computed(() => this.numbers().filter((number) => this.isTicked(number)));
  readonly allTicked = computed(
    () => this.numbers().length > 0 && this.ticked().length === this.numbers().length,
  );
  readonly someTicked = computed(() => this.ticked().length > 0 && !this.allTicked());
  /** True after a try without any tick. */
  readonly missing = computed(() => this.refused() && this.ticked().length === 0);

  constructor(
    private readonly parcels: Signal<readonly { trackingNumber: string }[]>,
    private readonly tickedAtFirst = false,
  ) {}

  isTicked(trackingNumber: string): boolean {
    return this.changed().has(trackingNumber) !== this.tickedAtFirst;
  }

  has(trackingNumber: string): boolean {
    return this.numbers().includes(trackingNumber);
  }

  tick(trackingNumbers: readonly string[], ticked: boolean): void {
    this.changed.update((changed) => {
      const next = new Set(changed);
      for (const number of trackingNumbers) {
        if (ticked === this.tickedAtFirst) {
          next.delete(number);
        } else {
          next.add(number);
        }
      }
      return next;
    });
  }

  tickAll(ticked: boolean): void {
    this.tick(this.numbers(), ticked);
  }

  /** Returns false, and lets the page explain it, when nothing is ticked. */
  check(): boolean {
    this.refused.set(this.ticked().length === 0);
    return !this.refused();
  }
}
