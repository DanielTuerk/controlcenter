import { ComponentFixture, TestBed } from '@angular/core/testing';

import { CommonComponent } from './common.component';
import {provideHttpClient} from '@angular/common/http';
import {HttpTestingController, provideHttpClientTesting} from '@angular/common/http/testing';
import {Subject} from 'rxjs';
import {startWith} from 'rxjs/operators';
import {WebSocketService} from '../../../shared/websocket/websocket.service';

describe('CommonComponent', () => {
  let component: CommonComponent;
  let fixture: ComponentFixture<CommonComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CommonComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(CommonComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  describe('backend is restarting while the page is opened', () => {
    const connected = new Subject<void>();

    function flush(status: number) {
      const options = status === 200 ? {} : {status, statusText: 'error'};
      const http = TestBed.inject(HttpTestingController);
      http.expectOne('/api/stations').flush(status === 200 ? [{id: 1, name: 'Berlin'}, {id: 2, name: 'Lissa'}] : null, options);
      if (status === 200) {
        http.expectOne('/api/config/station.default').flush('2');
      }
    }

    beforeEach(() => {
      TestBed.resetTestingModule();
      TestBed.configureTestingModule({
        imports: [CommonComponent],
        providers: [provideHttpClient(), provideHttpClientTesting()]
      });
      vi.spyOn(TestBed.inject(WebSocketService), 'onStartAndConnect')
        .mockReturnValue(connected.pipe(startWith(undefined)));
      fixture = TestBed.createComponent(CommonComponent);
      component = fixture.componentInstance;
      fixture.detectChanges();
    });

    it('should show the default station after the connection is back', () => {
      flush(504);
      expect(component['defaultStation']()).toBe(component['ALL_STATIONS']);

      connected.next();
      flush(200);
      expect(String(component['defaultStation']())).toBe('2');
    });
  });
});
