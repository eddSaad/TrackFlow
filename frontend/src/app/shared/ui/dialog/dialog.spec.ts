import { TestBed } from '@angular/core/testing';
import { TRANSLATIONS, translationsForTests } from '../../../core/i18n/translations.testing';
import { Dialog } from './dialog';
import { installDialogForTests } from './dialog.testing';

describe('Dialog', () => {
  async function open(busy = false) {
    installDialogForTests();
    TestBed.configureTestingModule({ imports: [Dialog, translationsForTests()] });
    const fixture = TestBed.createComponent(Dialog);
    document.body.append(fixture.nativeElement as HTMLElement);
    fixture.componentRef.setInput('heading', 'Add');
    fixture.componentRef.setInput('busy', busy);
    const closed = vi.fn();
    fixture.componentInstance.closed.subscribe(closed);
    await fixture.whenStable();
    const element = (fixture.nativeElement as HTMLElement).querySelector('dialog')!;
    return { fixture, element, closed };
  }

  it('opens as a modal, named by its title', async () => {
    const { element } = await open();

    expect(element.open).toBe(true);
    const title = element.querySelector(`#${element.getAttribute('aria-labelledby')}`);
    expect(title?.textContent).toBe('Add');
  });

  it('closes with Escape and with Cancel', async () => {
    const { element, closed } = await open();

    element.close(); // what the browser does on Escape
    expect(closed).toHaveBeenCalledTimes(1);

    const cancel = element.querySelector('button')!;
    expect(cancel.textContent?.trim()).toBe(TRANSLATIONS.en.dialog.cancel);
    cancel.click();
    expect(closed).toHaveBeenCalledTimes(2);
  });

  it('can name the button that closes it', async () => {
    const { fixture, element, closed } = await open();
    fixture.componentRef.setInput('closeLabel', 'Go back');
    await fixture.whenStable();

    const button = element.querySelector('button')!;
    expect(button.textContent?.trim()).toBe('Go back');
    button.click();
    expect(closed).toHaveBeenCalledTimes(1);
  });

  it('stays open while a request runs', async () => {
    const { element, closed } = await open(true);
    const escape = new Event('cancel', { cancelable: true });

    element.dispatchEvent(escape);
    expect(escape.defaultPrevented).toBe(true);
    element.close();

    expect(element.open).toBe(true);
    expect(closed).not.toHaveBeenCalled();
    expect(element.querySelector('button')!.disabled).toBe(true);
  });

  it('gives the focus back to the button that opened it', async () => {
    const opener = document.body.appendChild(document.createElement('button'));
    opener.focus();
    const { fixture, element } = await open();
    element.querySelector('button')!.focus();
    expect(document.activeElement).not.toBe(opener);

    fixture.destroy();

    expect(document.activeElement).toBe(opener);
    opener.remove();
  });
});
