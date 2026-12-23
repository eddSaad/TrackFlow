import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { translationsForTests } from '../../../core/i18n/translations.testing';
import { ShipmentSearch } from './shipment-search';

describe('ShipmentSearch', () => {
  async function search(text: string) {
    TestBed.configureTestingModule({
      imports: [ShipmentSearch, translationsForTests()],
      providers: [provideRouter([])],
    });
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    const fixture = TestBed.createComponent(ShipmentSearch);
    await fixture.whenStable();
    const page = fixture.nativeElement as HTMLElement;
    const input = page.querySelector('input')!;
    input.value = text;
    input.dispatchEvent(new Event('input'));
    page.querySelector('button')!.click();
    await fixture.whenStable();
    return { navigate, page };
  }

  it('trims the number and converts it to upper case', async () => {
    const { navigate } = await search('  tf-20261222-4b5d240a ');

    expect(navigate).toHaveBeenCalledWith(['/agent/shipments', 'TF-20261222-4B5D240A']);
  });

  it.each(['', '   '])('does not open a page for "%s"', async (text) => {
    const { navigate, page } = await search(text);

    expect(navigate).not.toHaveBeenCalled();
    expect(page.querySelector('#search-error')).not.toBeNull();
  });
});
