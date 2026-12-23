import { Language } from '../i18n/language.service';
import { Place } from './network.models';

export function placeName(place: Place, language: Language): string {
  return language === 'ar' ? place.nameAr : place.nameFr;
}

/** Name of the place with this code. An unknown code is shown as it is. */
export function nameOf(code: string, places: readonly Place[], language: Language): string {
  const place = places.find((candidate) => candidate.code === code);
  return place ? placeName(place, language) : code;
}

export function toPlaceOptions(places: readonly Place[], language: Language) {
  return places
    .map((place) => ({ value: place.code, label: placeName(place, language) }))
    .sort((a, b) => a.label.localeCompare(b.label, language));
}
