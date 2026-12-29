import {ChangeDetectionStrategy, Component} from '@angular/core';
import {MatCardContent, MatCardHeader, MatCardTitle} from "@angular/material/card";
import {ReactiveFormsModule} from "@angular/forms";
import {ConfigInputComponent} from "../config-input/config-input.component";
import {MatList, MatListItem} from "@angular/material/list";
import {ConfigToggleComponent} from "../config-toggle/config-toggle.component";

@Component({
  selector: 'app-scenario',
  imports: [
    MatCardContent,
    MatCardHeader,
    MatCardTitle,
    ReactiveFormsModule,
    ConfigInputComponent,
    ConfigToggleComponent,
    MatListItem,
    MatList
  ],
  templateUrl: './scenario.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './scenario.component.css'
})
export class ScenarioComponent {

  protected readonly HP_0_AFTER_TRAIN_PASS_DELAY_IN_SECONDS = "HP0_AFTER_TRAIN_PASS_DELAY_IN_SECONDS";
  protected readonly START_TRAIN_DELAY_SECONDS = "START_TRAIN_DELAY_SECONDS";
  protected readonly FINISH_ROUTE_DELAY_SECONDS = "FINISH_ROUTE_DELAY_SECONDS";
  protected readonly END_BLOCK_DEBOUNCE_IN_MILLIS = "END_BLOCK_DEBOUNCE_IN_MILLIS";
  protected readonly DRIVING_LEVEL_RAMP_ENABLED = "DRIVING_LEVEL_RAMP_ENABLED";
  protected readonly DRIVING_LEVEL_RAMP_STEP = "DRIVING_LEVEL_RAMP_STEP";
  protected readonly DRIVING_LEVEL_RAMP_INTERVAL_IN_MILLIS = "DRIVING_LEVEL_RAMP_INTERVAL_IN_MILLIS";
  protected readonly DEFAULT_START_DRIVING_LEVEL = "DEFAULT_START_DRIVING_LEVEL";
  protected readonly WAIT_FOR_FREE_TACK_TIMEOUT_IN_MINUTES = "WAIT_FOR_FREE_TACK_TIMEOUT_IN_MINUTES";
  protected readonly SCENARIO_STATISTIC_MAX_ENTRIES_PER_SCENARIO = "SCENARIO_STATISTIC_MAX_ENTRIES_PER_SCENARIO";
}
