import {ChangeDetectionStrategy, Component, inject, signal} from '@angular/core';
import {MatCardContent, MatCardHeader, MatCardTitle} from "@angular/material/card";
import {MatFormField, MatLabel, MatOption, MatSelect, MatSelectChange} from "@angular/material/select";
import {Station} from "../../../../shared/openapi-gen";
import {StationService} from "../../../shared/station.service";
import {ConfigService, KEY_STATION_DEFAULT} from "../../../shared/config.service";
import {WebSocketService} from "../../../shared/websocket/websocket.service";
import {takeUntilDestroyed} from "@angular/core/rxjs-interop";
import {switchMap, tap} from "rxjs/operators";

@Component({
  selector: 'app-common',
  imports: [
    MatCardHeader,
    MatCardTitle,
    MatCardContent,
    MatFormField,
    MatLabel,
    MatSelect,
    MatOption
  ],
  templateUrl: './common.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './common.component.css'
})
export class CommonComponent {

  private stationService = inject(StationService);
  private configService = inject(ConfigService);
  private webSocketService = inject(WebSocketService);

  /* stored instead of an empty value to reset the default to "all stations" */
  protected readonly ALL_STATIONS = 'all';

  protected stations = signal<Station[]>([]);
  protected defaultStation = signal(this.ALL_STATIONS);

  constructor() {
    this.webSocketService.onStartAndConnect().pipe(
      switchMap(() => this.stationService.loadStations()),
      tap(stations => this.stations.set(stations)),
      switchMap(() => this.configService.loadConfigValue(KEY_STATION_DEFAULT)),
      takeUntilDestroyed()
    ).subscribe(value => {
      if (this.stations().some(station => String(station.id) === value)) {
        this.defaultStation.set(value!);
      }
    });
  }

  protected updateDefaultStation(change: MatSelectChange): void {
    this.defaultStation.set(change.value);
    this.configService.saveConfigValue(KEY_STATION_DEFAULT, change.value).subscribe();
  }
}
