import { provideHttpClient, withInterceptors } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
  TestRequest,
} from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Routes, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { authInterceptor } from '../../core/auth/auth.interceptor';
import { Language, LanguageService } from '../../core/i18n/language.service';
import { translationsForTests } from '../../core/i18n/translations.testing';
import { installDialogForTests } from '../ui/dialog/dialog.testing';

/** A page in the real router, and what a person can do on it. */
export class PageForTests {
  private constructor(
    private readonly harness: RouterTestingHarness,
    readonly backend: HttpTestingController,
  ) {}

  static async open(url: string, routes: Routes): Promise<PageForTests> {
    localStorage.clear();
    document.documentElement.dir = 'ltr'; // another test can leave the page in Arabic
    installDialogForTests();
    TestBed.configureTestingModule({
      imports: [translationsForTests()],
      providers: [
        provideRouter(routes, withComponentInputBinding()),
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    const harness = await RouterTestingHarness.create();
    const page = new PageForTests(harness, TestBed.inject(HttpTestingController));
    await harness.navigateByUrl(url);
    await page.settle();
    return page;
  }

  async use(language: Language): Promise<void> {
    const languages = TestBed.inject(LanguageService);
    languages.use(language);
    await this.settle();
    if (languages.current() !== language) {
      throw new Error(`The page is not in "${language}"`);
    }
  }

  /** Transloco shows the key of a text that it does not find. */
  get missingTexts(): string[] {
    const found = [...this.element.querySelectorAll('[aria-label]')].map(
      (element) => element.getAttribute('aria-label') ?? '',
    );
    const nodes = document.createTreeWalker(this.element, NodeFilter.SHOW_TEXT);
    while (nodes.nextNode()) {
      found.push(nodes.currentNode.textContent ?? '');
    }
    return found.filter((text) => /(^|\s)[a-z]\w*(\.\w+)+(\s|$)/.test(text));
  }

  get element(): HTMLElement {
    return this.harness.fixture.nativeElement as HTMLElement;
  }

  async settle(): Promise<void> {
    await new Promise((resolve) => setTimeout(resolve));
    this.harness.detectChanges();
    await new Promise((resolve) => setTimeout(resolve));
    this.harness.detectChanges();
  }

  request(method: string, url: string): TestRequest {
    return this.backend.expectOne((call) => call.method === method && call.url === url);
  }

  async answer(method: string, url: string, body: object | null): Promise<TestRequest> {
    const request = this.request(method, url);
    request.flush(body);
    await this.settle();
    return request;
  }

  async fail(method: string, url: string, status: number, details: object = {}): Promise<void> {
    const body = { message: 'backend text', ...details };
    this.request(method, url).flush(body, { status, statusText: 'Error' });
    await this.settle();
    if (this.element.textContent.includes('backend text')) {
      throw new Error('The page shows the message of the backend');
    }
  }

  /** Buttons with this text, or with this accessible name. */
  buttons(name: string, root: Element = this.element): HTMLButtonElement[] {
    return [...root.querySelectorAll('button')].filter(
      (button) => (button.getAttribute('aria-label') ?? button.textContent?.trim()) === name,
    );
  }

  async click(name: string, root?: Element): Promise<void> {
    const [button] = this.buttons(name, root);
    if (!button) {
      throw new Error(`No button "${name}"`);
    }
    button.click();
    await this.settle();
  }

  async fill(values: Record<string, string>): Promise<void> {
    for (const [id, value] of Object.entries(values)) {
      const field = this.element.querySelector<HTMLInputElement | HTMLSelectElement>(
        `[id="${id}"]`,
      )!;
      field.value = value;
      field.dispatchEvent(new Event('input', { bubbles: true }));
      field.dispatchEvent(new Event('change', { bubbles: true }));
      await this.settle();
    }
  }

  async choose(value: string): Promise<void> {
    this.element.querySelector<HTMLInputElement>(`input[type=radio][value=${value}]`)!.click();
    await this.settle();
  }

  value(id: string): string {
    return this.element.querySelector<HTMLInputElement>(`[id="${id}"]`)!.value;
  }

  options(id: string): (string | undefined)[] {
    return [...this.element.querySelectorAll(`[id="${id}"] option`)].map((option) =>
      option.textContent?.trim(),
    );
  }

  tabs(): (string | undefined)[] {
    return [...this.element.querySelectorAll('[role=tab] .tab__text')].map(textOf);
  }

  /** Content of the chosen tab. */
  get panel(): HTMLElement {
    return this.element.querySelector<HTMLElement>('[role=tabpanel]:not([hidden])')!;
  }

  async openTab(text: string): Promise<void> {
    const tab = [...this.element.querySelectorAll<HTMLElement>('[role=tab]')].find((candidate) =>
      textOf(candidate)?.includes(text),
    );
    tab!.click();
    await this.settle();
  }

  /** The cells of each row of the chosen tab, without the box to tick. */
  get cells(): (string | undefined)[][] {
    return [...this.panel.querySelectorAll('tbody tr')].map((row) =>
      [...row.querySelectorAll('th, td:not(.table__tick)')].map(textOf),
    );
  }

  /** The box with this label. */
  box(label: string, root: Element = this.panel): HTMLInputElement {
    const boxes = [...root.querySelectorAll<HTMLInputElement>('input[type=checkbox]')];
    const box = boxes.find(
      (candidate) =>
        (candidate.getAttribute('aria-label') ?? textOf(candidate.closest('label')!)) === label,
    );
    if (!box) {
      throw new Error(`No box "${label}"`);
    }
    return box;
  }

  async tick(...labels: string[]): Promise<void> {
    for (const label of labels) {
      this.box(label).click();
      await this.settle();
    }
  }

  get dialog(): HTMLDialogElement | null {
    return this.element.querySelector('dialog');
  }

  get alert(): string | undefined {
    return this.element.querySelector('[role=alert]')?.textContent;
  }

  get success(): string | undefined {
    return this.element.querySelector('app-success-message')?.textContent?.trim();
  }

  get rows(): HTMLTableRowElement[] {
    return [...this.element.querySelectorAll<HTMLTableRowElement>('tbody tr')];
  }

  get names(): (string | undefined)[] {
    return this.rows.map((row) => row.querySelector('strong')?.textContent);
  }
}

/** Text of an element as it is read: on one line. */
export function textOf(element: Element): string | undefined {
  return element.textContent?.replace(/\s+/g, ' ').trim();
}
