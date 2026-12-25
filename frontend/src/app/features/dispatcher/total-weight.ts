export function totalWeight(parcels: readonly { weightKg: number }[]): number {
  return parcels.reduce((total, { weightKg }) => total + weightKg, 0);
}
