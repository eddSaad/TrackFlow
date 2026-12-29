import { computed, Signal, signal } from '@angular/core';

/** The ticked lines of a list. A line that leaves the list is no longer ticked. */
export class Selection {
  /** Lines whose tick is not the one they had at first. */
  private readonly changed = signal<ReadonlySet<string>>(new Set());
  private readonly refused = signal(false);

  readonly ticked = computed(() => this.ids().filter((id) => this.isTicked(id)));
  readonly allTicked = computed(
    () => this.ids().length > 0 && this.ticked().length === this.ids().length,
  );
  readonly someTicked = computed(() => this.ticked().length > 0 && !this.allTicked());
  /** True after a try without any tick. */
  readonly missing = computed(() => this.refused() && this.ticked().length === 0);

  constructor(
    private readonly ids: Signal<readonly string[]>,
    private readonly tickedAtFirst = false,
  ) {}

  isTicked(id: string): boolean {
    return this.changed().has(id) !== this.tickedAtFirst;
  }

  has(id: string): boolean {
    return this.ids().includes(id);
  }

  tick(ids: readonly string[], ticked: boolean): void {
    this.changed.update((changed) => {
      const next = new Set(changed);
      for (const id of ids) {
        if (ticked === this.tickedAtFirst) {
          next.delete(id);
        } else {
          next.add(id);
        }
      }
      return next;
    });
  }

  tickAll(ticked: boolean): void {
    this.tick(this.ids(), ticked);
  }

  /** Returns false, and lets the page explain it, when nothing is ticked. */
  check(): boolean {
    this.refused.set(this.ticked().length === 0);
    return !this.refused();
  }
}
