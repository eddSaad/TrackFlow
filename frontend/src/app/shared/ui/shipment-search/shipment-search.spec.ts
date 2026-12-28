import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { TRANSLATIONS, translationsForTests } from '../../../core/i18n/translations.testing';
import { ShipmentSearch } from './shipment-search';

describe('ShipmentSearch', () => {
  async function search(text: string, current = '') {
    TestBed.configureTestingModule({
      imports: [ShipmentSearch, translationsForTests()],
      providers: [provideRouter([])],
    });
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    const fixture = TestBed.createComponent(ShipmentSearch);
    fixture.componentRef.setInput('pageUrl', '/agent/shipments');
    fixture.componentRef.setInput('trackingNumber', current);
    const again = vi.fn();
    fixture.componentInstance.again.subscribe(again);
    await fixture.whenStable();
    const page = fixture.nativeElement as HTMLElement;
    const input = page.querySelector('input')!;
    input.value = text;
    input.dispatchEvent(new Event('input'));
    page.querySelector('button')!.click();
    await fixture.whenStable();
    return { again, navigate, page };
  }

  it('removes the spaces and converts the number to upper case', async () => {
    const { navigate } = await search('  tf-20261222 -4b5d240a ');

    expect(navigate).toHaveBeenCalledWith(['/agent/shipments', 'TF-20261222-4B5D240A']);
  });

  it('asks again the number of the current page', async () => {
    const { again, navigate } = await search('tf-1', 'TF-1');

    expect(again).toHaveBeenCalledOnce();
    expect(navigate).not.toHaveBeenCalled();
  });

  it.each(['', '   '])('does not open a page for "%s"', async (text) => {
    const { navigate, page } = await search(text);

    expect(navigate).not.toHaveBeenCalled();
    expect(page.querySelector('#search-error')?.textContent).toBe(
      TRANSLATIONS.en.shipmentSearch.empty,
    );
  });
});
