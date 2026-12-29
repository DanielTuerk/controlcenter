import {ComponentFixture, TestBed} from '@angular/core/testing';
import {provideHttpClientTesting} from '@angular/common/http/testing';

import {ConfigToggleComponent} from './config-toggle.component';

describe('ConfigToggleComponent', () => {
  let component: ConfigToggleComponent;
  let fixture: ComponentFixture<ConfigToggleComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ConfigToggleComponent],
      providers: [provideHttpClientTesting()]
    })
      .compileComponents();

    fixture = TestBed.createComponent(ConfigToggleComponent);
    component = fixture.componentInstance;
    fixture.componentRef.setInput('configKey', '');
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
