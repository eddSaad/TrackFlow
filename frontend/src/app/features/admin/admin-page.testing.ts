import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
  TestRequest,
} from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { translationsForTests } from '../../core/i18n/translations.testing';
import { installDialogForTests } from '../../shared/ui/dialog/dialog.testing';
import { AgenciesPage } from './agencies/agencies';
import { StaffListPage } from './staff/staff';

/** An admin page in the real router, and what a person can do on it. */
export class AdminPageForTests {
  private constructor(
    private readonly harness: RouterTestingHarness,
    readonly backend: HttpTestingController,
  ) {}

  static async open(url: string): Promise<AdminPageForTests> {
    localStorage.clear();
    installDialogForTests();
    TestBed.configureTestingModule({
      imports: [translationsForTests()],
      providers: [
        provideRouter(
          [
            { path: 'admin/agencies', component: AgenciesPage },
            { path: 'admin/staff', component: StaffListPage },
          ],
          withComponentInputBinding(),
        ),
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });
    const harness = await RouterTestingHarness.create();
    const page = new AdminPageForTests(harness, TestBed.inject(HttpTestingController));
    await harness.navigateByUrl(url);
    await page.settle();
    return page;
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

  async fail(method: string, url: string, status: number): Promise<void> {
    this.request(method, url).flush({ message: 'backend text' }, { status, statusText: 'Error' });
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
      const field = this.element.querySelector<HTMLInputElement | HTMLSelectElement>(`#${id}`)!;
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
    return this.element.querySelector<HTMLInputElement>(`#${id}`)!.value;
  }

  options(id: string): (string | undefined)[] {
    return [...this.element.querySelectorAll(`#${id} option`)].map((option) =>
      option.textContent?.trim(),
    );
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
