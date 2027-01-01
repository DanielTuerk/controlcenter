import {TestBed} from '@angular/core/testing';
import {MatDialog} from '@angular/material/dialog';
import {of} from 'rxjs';
import {RUNSTATE} from '../../shared/openapi-gen';
import {ScenarioService} from './scenario.service';
import {TrackChangeGuard} from './track-change-guard.service';
import {ScenarioSubscription} from './websocket/scenario.subscription';

describe('TrackChangeGuard', () => {
  let states: any[];
  let schedules: any[];
  let dialogResult: boolean | undefined;
  let openedWith: any[];

  beforeEach(() => {
    states = [];
    schedules = [];
    dialogResult = undefined;
    openedWith = [];
    TestBed.configureTestingModule({
      providers: [
        {
          provide: ScenarioSubscription,
          useValue: {scenarioStateChanged: () => of(...states), scenarioSchedule: () => of(...schedules)}
        },
        {provide: ScenarioService, useValue: {loadScenarios: () => of([{id: 1, name: 'A'}, {id: 2, name: 'B'}])}},
        {
          provide: MatDialog, useValue: {
            open: (_: any, config: any) => {
              openedWith.push(config.data);
              return {afterClosed: () => of(dialogResult)};
            }
          }
        }
      ]
    });
  });

  function confirmed(): boolean {
    let result = false;
    TestBed.inject(TrackChangeGuard).confirm().subscribe(() => result = true);
    return result;
  }

  it('should not ask without active scenarios', () => {
    states = [{itemId: 1, state: RUNSTATE.Success}];
    schedules = [{scenarioId: 2, on: false}];

    expect(confirmed()).toBe(true);
    expect(openedWith).toEqual([]);
  });

  it('should name running and scheduled scenarios and stop on cancel', () => {
    states = [{itemId: 1, state: RUNSTATE.Running}];
    schedules = [{scenarioId: 1, on: true}, {scenarioId: 2, on: true}];

    expect(confirmed()).toBe(false);
    expect(openedWith).toEqual([{running: ['A'], scheduled: ['B']}]);
  });

  it('should continue after the confirmation', () => {
    schedules = [{scenarioId: 2, on: true}];
    dialogResult = true;

    expect(confirmed()).toBe(true);
    expect(openedWith.length).toBe(1);
  });

  it('should ignore deleted scenarios', () => {
    schedules = [{scenarioId: 99, on: true}];

    expect(confirmed()).toBe(true);
    expect(openedWith).toEqual([]);
  });
});
