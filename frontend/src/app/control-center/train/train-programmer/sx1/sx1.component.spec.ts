import {ComponentFixture, TestBed} from '@angular/core/testing';
import {provideHttpClient} from '@angular/common/http';
import {HttpTestingController, provideHttpClientTesting} from '@angular/common/http/testing';

import {Sx1Component} from './sx1.component';

describe('Sx1Component', () => {
  let component: Sx1Component;
  let fixture: ComponentFixture<Sx1Component>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Sx1Component],
      providers: [provideHttpClient(), provideHttpClientTesting()]
    })
      .compileComponents();

    fixture = TestBed.createComponent(Sx1Component);
    component = fixture.componentInstance;
    fixture.detectChanges();
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  function enter(name: string, value: string) {
    const input = fixture.nativeElement.querySelector(`input[name="${name}"]`) as HTMLInputElement;
    input.value = value;
    input.dispatchEvent(new Event('input'));
  }

  function writeButtons(): HTMLButtonElement[] {
    const buttons = fixture.nativeElement.querySelectorAll('button');
    return [buttons[1], buttons[3]];
  }

  it('should not allow to write while values are missing', () => {
    enter('address', '24');
    fixture.detectChanges();

    expect(writeButtons().map(button => button.disabled)).toEqual([true, true]);
  });

  it('should write the values entered in the form', () => {
    const element: HTMLElement = fixture.nativeElement;
    enter('address', '24');
    enter('vmax', '5');
    enter('afb', '3');
    enter('pulseWidth', '2');
    element.querySelector<HTMLInputElement>('mat-checkbox[name="twoPartStop"] input')!.click();

    fixture.detectChanges();
    writeButtons()[0].click();

    const request = TestBed.inject(HttpTestingController).expectOne('/api/train-programmer/SX1');
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual(
      {type: 'SX1', address: 24, twoPartStop: true, vmax: 5, afb: 3, pulseWidth: 2});
  });

  it('should write the advanced values entered in the form', async () => {
    const element: HTMLElement = fixture.nativeElement;
    element.querySelector<HTMLInputElement>('mat-checkbox[name="afb"] input')!.click();
    element.querySelector<HTMLInputElement>('mat-checkbox[name="swapLightConnection"] input')!.click();
    enter('ruleVariant', '4');
    element.querySelector<HTMLElement>('mat-select[name="auxChannel"]')!.click();
    fixture.detectChanges();
    await fixture.whenStable();
    document.querySelector<HTMLElement>('mat-option')!.click();
    fixture.detectChanges();

    writeButtons()[1].click();

    const request = TestBed.inject(HttpTestingController).expectOne('/api/train-programmer/SX1_EXTENDED');
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual({
      type: 'SX1_EXTENDED', swapRailConnection: false, swapEngineConnection: false, swapLightConnection: true,
      afb: true, auxChannel: 'NONE', ruleVariant: 4
    });
  });

  it('should show an overlay while the FCC works', () => {
    const element: HTMLElement = fixture.nativeElement;
    expect(element.querySelector('.busy-overlay')).toBeNull();

    element.querySelectorAll<HTMLButtonElement>('button')[2].click();
    fixture.detectChanges();

    expect(element.querySelector('.busy-overlay')).not.toBeNull();

    TestBed.inject(HttpTestingController).expectOne('/api/train-programmer/SX1_EXTENDED').flush(
      {type: 'SX1_EXTENDED', afb: true, ruleVariant: 3});
    fixture.detectChanges();

    expect(element.querySelector('.busy-overlay')).toBeNull();
  });

  it('should hide the overlay after a failed command', () => {
    const element: HTMLElement = fixture.nativeElement;

    element.querySelectorAll<HTMLButtonElement>('button')[2].click();
    TestBed.inject(HttpTestingController).expectOne('/api/train-programmer/SX1_EXTENDED')
      .flush('timeout', {status: 502, statusText: 'Bad Gateway'});
    fixture.detectChanges();

    expect(element.querySelector('.busy-overlay')).toBeNull();
  });

  it('should show the advanced values read from the decoder', async () => {
    const element: HTMLElement = fixture.nativeElement;

    element.querySelectorAll<HTMLButtonElement>('button')[2].click();
    TestBed.inject(HttpTestingController).expectOne('/api/train-programmer/SX1_EXTENDED').flush({
      type: 'SX1_EXTENDED', swapRailConnection: true, swapEngineConnection: false, swapLightConnection: false,
      afb: true, auxChannel: 'NONE', ruleVariant: 3
    });
    // ngModel writes the values asynchronously, the checkboxes need a second change detection
    for (let i = 0; i < 2; i++) {
      fixture.detectChanges();
      await fixture.whenStable();
    }

    expect(element.querySelector<HTMLInputElement>('input[name="ruleVariant"]')!.value).toBe('3');
    expect(element.querySelector<HTMLInputElement>('mat-checkbox[name="swapRailConnection"] input')!.checked)
      .toBe(true);
    expect(element.querySelector<HTMLInputElement>('mat-checkbox[name="afb"] input')!.checked).toBe(true);
  });
});
