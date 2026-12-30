import {ComponentFixture, TestBed} from '@angular/core/testing';
import {provideRouter} from '@angular/router';

import {StationComponent} from './station.component';
import {provideHttpClient} from '@angular/common/http';
import {HttpTestingController, provideHttpClientTesting} from '@angular/common/http/testing';
import {Subject} from 'rxjs';
import {startWith} from 'rxjs/operators';
import {WebSocketService} from '../../shared/websocket/websocket.service';
import {MatSelectChange} from '@angular/material/select';

describe('StationComponent', () => {
  let component: StationComponent;
  let fixture: ComponentFixture<StationComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [StationComponent],
      providers: [provideRouter([])]
    })
    .compileComponents();

    fixture = TestBed.createComponent(StationComponent);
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
        imports: [StationComponent],
        providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()]
      });
      vi.spyOn(TestBed.inject(WebSocketService), 'onStartAndConnect')
        .mockReturnValue(connected.pipe(startWith(undefined)));
      fixture = TestBed.createComponent(StationComponent);
      component = fixture.componentInstance;
      fixture.detectChanges();
    });

    it('should show the default station after the connection is back', () => {
      flush(504);
      expect(component['selectedStationId']()).toBe(component['ALL_STATIONS']);

      connected.next();
      flush(200);
      expect(String(component['selectedStationId']())).toBe('2');
    });

    it('should keep the station selected by the user on a reconnect', () => {
      flush(200);
      component['onStationSelectionChange']({value: 1} as MatSelectChange);

      connected.next();
      flush(200);
      expect(component['selectedStationId']()).toBe(1);
    });
  });
});
