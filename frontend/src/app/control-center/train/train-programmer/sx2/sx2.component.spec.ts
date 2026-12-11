import {ComponentFixture, TestBed} from '@angular/core/testing';
import {provideHttpClient} from '@angular/common/http';
import {HttpTestingController, provideHttpClientTesting} from '@angular/common/http/testing';

import {Sx2Component} from './sx2.component';

describe('Sx2Component', () => {
  let fixture: ComponentFixture<Sx2Component>;
  let element: HTMLElement;
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Sx2Component],
      providers: [provideHttpClient(), provideHttpClientTesting()]
    })
      .compileComponents();

    fixture = TestBed.createComponent(Sx2Component);
    element = fixture.nativeElement;
    http = TestBed.inject(HttpTestingController);
    fixture.autoDetectChanges();
    await fixture.whenStable();
  });

  afterEach(() => http.verify());

  const input = (name: string) => element.querySelector<HTMLInputElement>(`input[name="${name}"]`)!;

  const row = (par: string) => element.querySelector<HTMLInputElement>(`tr[data-par="${par}"] input`)!;

  const type = async (target: HTMLInputElement, value: string) => {
    target.value = value;
    target.dispatchEvent(new Event('input'));
    await fixture.whenStable();
  };

  const enter = (name: string, value: string) => type(input(name), value);

  const enterRow = (par: string, value: string) => type(row(par), value);

  const click = async (selector: string) => {
    element.querySelector<HTMLButtonElement>(selector)!.click();
    await fixture.whenStable();
  };

  const answer = async (method: string, par: number, body: object | null) => {
    const request = http.expectOne(`/api/train-programmer/sx2/${par}`);
    expect(request.request.method).toBe(method);
    request.flush(body);
    await fixture.whenStable();
    return request.request.body;
  };

  it('should not read anything initially', () => {
    http.expectNone(() => true);
  });

  it('should read the address from two parameters', async () => {
    await click('.read-address');
    await answer('GET', 1, {parameter: 1, value: 34});
    await answer('GET', 2, {parameter: 2, value: 12});

    expect(input('address').value).toBe('1234');
  });

  it('should write the address into two parameters', async () => {
    await enter('address', '5678');

    await click('.write-address');

    expect(await answer('PUT', 1, null)).toEqual({value: 78});
    expect(await answer('PUT', 2, null)).toEqual({value: 56});
    expect(input('address').value).toBe('5678');
  });

  it('should not write the second part of the address if the first one fails', async () => {
    await enter('address', '5678');
    await click('.write-address');

    http.expectOne('/api/train-programmer/sx2/1').flush('rejected', {status: 502, statusText: 'Bad Gateway'});

    http.expectNone('/api/train-programmer/sx2/2');
  });

  it('should read and write only the chosen parameter', async () => {
    await click('tr[data-par="11"] .read');
    await answer('GET', 11, {parameter: 11, value: 7});
    expect(row('11').value).toBe('7');

    await enterRow('11', '9');
    await click('tr[data-par="11"] .write');

    expect(await answer('PUT', 11, null)).toEqual({value: 9});
  });

  it('should not write a value outside of the range', async () => {
    await enterRow('31', '2');

    expect(element.querySelector<HTMLButtonElement>('tr[data-par="31"] .write')!.disabled).toBe(true);
  });

  it('should clear the dependent value after writing', async () => {
    await enterRow('75', '4');
    await enterRow('63', '8');

    await click('tr[data-par="63"] .write');
    await answer('PUT', 63, null);

    expect(row('75').value).toBe('');
  });

  it('should not write read only parameters', async () => {
    expect(element.querySelector('tr[data-par="101"] .write')).toBeNull();

    await enter('freeParameter', '101');
    await enter('freeValue', '101');

    expect(element.querySelector<HTMLButtonElement>('.write-free')!.disabled).toBe(true);
  });

  it('should read any parameter', async () => {
    await enter('freeParameter', '999');

    await click('.read-free');
    await answer('GET', 999, {parameter: 999, value: 1});

    expect(input('freeValue').value).toBe('1');
  });

  it('should filter the parameters by name', async () => {
    await enter('filter', 'braking time');

    const rows = element.querySelectorAll('tbody tr');
    expect(rows.length).toBe(1);
    expect(rows[0].getAttribute('data-par')).toBe('12');
  });
});
