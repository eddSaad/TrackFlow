import ar from '../../../../public/i18n/ar.json';
import en from '../../../../public/i18n/en.json';
import fr from '../../../../public/i18n/fr.json';

function keysOf(value: object, prefix = ''): string[] {
  return Object.entries(value)
    .flatMap(([key, child]: [string, unknown]) =>
      typeof child === 'object' && child !== null
        ? keysOf(child, `${prefix}${key}.`)
        : [`${prefix}${key}`],
    )
    .sort();
}

describe('translations', () => {
  it.each([
    ['fr', fr],
    ['ar', ar],
  ])('%s has exactly the same keys as en', (_language, translation) => {
    expect(keysOf(translation)).toEqual(keysOf(en));
  });
});
