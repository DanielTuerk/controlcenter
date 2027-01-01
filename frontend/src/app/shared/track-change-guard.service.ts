import {inject, Injectable} from "@angular/core";
import {MatDialog} from "@angular/material/dialog";
import {filter, map, Observable, of, switchMap} from "rxjs";
import {RUNSTATE} from "../../shared/openapi-gen";
import {
  ActiveScenariosDialogComponent,
  ActiveScenariosDialogData
} from "../control-center/common/active-scenarios-dialog/active-scenarios-dialog.component";
import {ScenarioService} from "./scenario.service";
import {ScenarioSubscription} from "./websocket/scenario.subscription";

/**
 * Warns before a change of the track while scenarios are running or scheduled. A running scenario keeps the old track
 * until its end, a scheduled one can start between two changes.
 */
@Injectable({providedIn: 'root'})
export class TrackChangeGuard {
  private dialog = inject(MatDialog);
  private scenarioService = inject(ScenarioService);
  private scenarioSubscription = inject(ScenarioSubscription);

  /**
   * Emits once if the track can be changed, completes without a value if the user cancels.
   */
  confirm(): Observable<void> {
    const running = this.runningScenarioIds();
    const scheduled = this.scheduledScenarioIds();
    if (running.size === 0 && scheduled.size === 0) {
      return of(undefined);
    }
    return this.scenarioService.loadScenarios().pipe(
      // the states of deleted scenarios are still replayed, so only use the existing ones
      map(scenarios => ({
        running: scenarios.filter(x => running.has(x.id!)).map(x => x.name!),
        scheduled: scenarios.filter(x => scheduled.has(x.id!) && !running.has(x.id!)).map(x => x.name!)
      })),
      switchMap(data => data.running.length + data.scheduled.length === 0 ? of(true) : this.openDialog(data)),
      filter(confirmed => confirmed === true),
      map(() => undefined)
    );
  }

  private openDialog(data: ActiveScenariosDialogData): Observable<boolean | undefined> {
    return this.dialog.open<ActiveScenariosDialogComponent, ActiveScenariosDialogData, boolean>(
      ActiveScenariosDialogComponent, {data}).afterClosed();
  }

  private runningScenarioIds(): Set<number> {
    return new Set(this.currentStates(this.scenarioSubscription.scenarioStateChanged())
      .filter(event => event.state === RUNSTATE.Running)
      .map(event => event.itemId!));
  }

  private scheduledScenarioIds(): Set<number> {
    return new Set(this.currentStates(this.scenarioSubscription.scenarioSchedule())
      .filter(event => event.on)
      .map(event => event.scenarioId!));
  }

  /** The latest event of each scenario is replayed synchronously on subscribe. */
  private currentStates<T>(events: Observable<T>): T[] {
    const states: T[] = [];
    events.subscribe(event => states.push(event)).unsubscribe();
    return states;
  }
}
