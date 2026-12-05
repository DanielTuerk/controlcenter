import { ComponentFixture, TestBed } from '@angular/core/testing';

import { Sx2Component } from './sx2.component';

describe('Sx2Component', () => {
  let component: Sx2Component;
  let fixture: ComponentFixture<Sx2Component>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Sx2Component]
    })
    .compileComponents();

    fixture = TestBed.createComponent(Sx2Component);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
