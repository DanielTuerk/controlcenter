import {ComponentFixture, TestBed} from '@angular/core/testing';
import {provideHttpClient} from '@angular/common/http';
import {HttpTestingController, provideHttpClientTesting} from '@angular/common/http/testing';

import {TrainProgrammerComponent} from './train-programmer.component';

describe('TrainProgrammerComponent', () => {
  let component: TrainProgrammerComponent;
  let fixture: ComponentFixture<TrainProgrammerComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [TrainProgrammerComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()]
    })
    .compileComponents();

    fixture = TestBed.createComponent(TrainProgrammerComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should show the firmware version of the FCC', () => {
    const button = fixture.nativeElement.querySelector('.firmware button') as HTMLButtonElement;
    button.click();

    const request = TestBed.inject(HttpTestingController).expectOne('/api/train-programmer/firmware-version');
    expect(request.request.method).toBe('GET');
    request.flush({major: 1, minor: 5, version: '1.05'});
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.firmware-version').textContent).toContain('1.05');
  });

  it('should leave the programmer mode on destroy', () => {
    fixture.destroy();

    const request = TestBed.inject(HttpTestingController).expectOne('/api/train-programmer/mode');
    expect(request.request.method).toBe('DELETE');
  });
});
