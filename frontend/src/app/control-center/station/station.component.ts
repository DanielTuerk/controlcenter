import {ChangeDetectionStrategy, Component, computed, inject, OnDestroy, signal, WritableSignal} from '@angular/core';
import {MatCard, MatCardContent, MatCardHeader, MatCardTitle} from "@angular/material/card";
import {MatTableModule} from "@angular/material/table";
import {MatIconButton} from "@angular/material/button";
import {MatIcon} from "@angular/material/icon";
import {MatFormField, MatLabel} from "@angular/material/form-field";
import {MatSelect, MatSelectChange} from "@angular/material/select";
import {MatOption} from "@angular/material/core";
import {Station, StationBoardArrivalEvent, StationBoardDepartureEvent} from "../../../shared/openapi-gen";
import {StationSubscription} from "../../shared/websocket/station.subscription";
import {StationService} from "../../shared/station.service";
import {MatDivider} from "@angular/material/list";
import {ActivatedRoute, RouterLink} from "@angular/router";
import {ConfigService, KEY_STATION_DEFAULT} from "../../shared/config.service";
import {WebSocketService} from "../../shared/websocket/websocket.service";
import {takeUntilDestroyed} from "@angular/core/rxjs-interop";
import {switchMap, tap} from "rxjs/operators";

@Component({
  selector: 'app-station',
  imports: [
    MatCard,
    MatCardContent,
    MatCardHeader,
    MatCardTitle,
    MatTableModule,
    MatIconButton,
    MatIcon,
    MatDivider,
    MatFormField,
    MatLabel,
    MatSelect,
    MatOption,
    RouterLink
  ],
  templateUrl: './station.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './station.component.css'
})
export class StationComponent implements OnDestroy {

  private stationSubscription = inject(StationSubscription);
  private stationService = inject(StationService);
  private configService = inject(ConfigService);
  private webSocketService = inject(WebSocketService);

  /* the popout window shows only the board, so it offers no way to leave or duplicate it */
  protected readonly isPopout = inject(ActivatedRoute).snapshot.data['popout'] === true;

  protected arrivals = signal<StationBoardArrivalEvent[]>([]);
  protected departures = signal<StationBoardDepartureEvent[]>([]);

  protected stations = signal<Station[]>([]);
  /* '' is used as the "all stations" sentinel instead of null/undefined, because
   * mat-select treats null/undefined as "nothing selected" and won't render an
   * option bound to those values as the chosen one.
   */
  protected readonly ALL_STATIONS = '';
  protected selectedStationId = signal<number | string>(this.ALL_STATIONS);
  private selectedByUser = false;

  protected filteredArrivals = computed(() =>
    this.sortByTime(this.filterByStation(this.arrivals(), this.selectedStationId())));
  protected filteredDepartures = computed(() =>
    this.sortByTime(this.filterByStation(this.departures(), this.selectedStationId())));

  private stationNames = computed(() =>
    new Map(this.stations().map(station => [station.id, station.name])));

  protected arrivalColumns = computed(() =>
    this.visibleColumns(['station', 'platform', 'train', 'time', 'source', 'information']));
  protected departureColumns = computed(() =>
    this.visibleColumns(['station', 'platform', 'train', 'time', 'target', 'information']));

  private arrivalTtlTimers = new Map<string, ReturnType<typeof setTimeout>>();
  private departureTtlTimers = new Map<string, ReturnType<typeof setTimeout>>();

  constructor() {
    this.webSocketService.onStartAndConnect().pipe(
      switchMap(() => this.stationService.loadStations()),
      tap(stations => this.stations.set(stations)),
      switchMap(() => this.configService.loadConfigValue(KEY_STATION_DEFAULT)),
      takeUntilDestroyed()
    ).subscribe(value => this.selectDefaultStation(value));

    this.stationSubscription.stationBoardArrival().subscribe(event =>
      this.upsertWithTtl(this.arrivals, this.arrivalTtlTimers, event));

    this.stationSubscription.stationBoardDeparture().subscribe(event =>
      this.upsertWithTtl(this.departures, this.departureTtlTimers, event));
  }

  protected onStationSelectionChange(change: MatSelectChange): void {
    this.selectedByUser = true;
    this.selectedStationId.set(change.value);
  }

  ngOnDestroy(): void {
    [this.arrivalTtlTimers, this.departureTtlTimers]
      .forEach(timers => timers.forEach(timer => clearTimeout(timer)));
  }

  protected openPopout(): void {
    window.open('/cc/station-board-popout', 'stationBoardPopout', 'popup,width=1200,height=800');
  }

  /* keeps "all stations" if no default is configured or the configured station no longer exists,
   * and the station which the user has selected before a reconnect */
  private selectDefaultStation(defaultStationId: string | null): void {
    const station = this.stations().find(s => String(s.id) === defaultStationId);
    if (!this.selectedByUser && station?.id !== undefined) {
      this.selectedStationId.set(station.id);
    }
  }

  protected stationName(stationId?: number): string {
    return this.stationNames().get(stationId) ?? '';
  }

  /* the station column is redundant as long as the board is filtered to a single station */
  private visibleColumns(columns: string[]): string[] {
    return this.selectedStationId() === this.ALL_STATIONS
      ? columns
      : columns.filter(column => column !== 'station');
  }

  /* localExpiresAt is set by the WebSocketService when the event is received */
  private upsertWithTtl<T extends { stationInfo?: { key?: string }, localExpiresAt?: number }>(
    list: WritableSignal<T[]>, timers: Map<string, ReturnType<typeof setTimeout>>, event: T
  ): void {
    const key = event.stationInfo?.key;
    if (key === undefined) return;

    const remainingInMs = (event.localExpiresAt ?? 0) - Date.now();
    const remove = () => {
      list.update(entries => entries.filter(entry => entry.stationInfo?.key !== key));
      timers.delete(key);
    };

    clearTimeout(timers.get(key));
    if (remainingInMs <= 0) {
      remove();
      return;
    }
    list.update(entries => this.upsertByKey(entries, event));
    timers.set(key, setTimeout(remove, remainingInMs));
  }

  private upsertByKey<T extends { stationInfo?: { key?: string } }>(list: T[], event: T): T[] {
    const index = list.findIndex(entry => entry.stationInfo?.key === event.stationInfo?.key);
    if (index === -1) {
      return [...list, event];
    }
    return list.map((entry, i) => i === index ? event : entry);
  }

  private sortByTime<T extends { stationInfo?: { timeText?: string } }>(list: T[]): T[] {
    return [...list].sort((a, b) =>
      (a.stationInfo?.timeText ?? '').localeCompare(b.stationInfo?.timeText ?? ''));
  }

  private filterByStation<T extends {
    stationInfo?: { stationId?: number }
  }>(list: T[], stationId: number | string): T[] {
    if (stationId === this.ALL_STATIONS) {
      return list;
    }
    return list.filter(entry => entry.stationInfo?.stationId === stationId);
  }
}
