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

  it('should write the values entered in the form', () => {
    const element: HTMLElement = fixture.nativeElement;
    const address = element.querySelector<HTMLInputElement>('input[name="address"]')!;
    address.value = '24';
    address.dispatchEvent(new Event('input'));
    element.querySelector<HTMLInputElement>('mat-checkbox[name="twoPartStop"] input')!.click();

    element.querySelectorAll<HTMLButtonElement>('button')[1].click();

    const request = TestBed.inject(HttpTestingController).expectOne('/api/train-programmer/SX1');
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual({type: 'SX1', address: 24, twoPartStop: true});
  });
});
