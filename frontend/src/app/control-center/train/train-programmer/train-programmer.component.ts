import {Component, inject, OnDestroy, signal} from '@angular/core';
import {MatTab, MatTabGroup} from "@angular/material/tabs";
import {MatButton, MatIconButton} from "@angular/material/button";
import {MatIcon} from "@angular/material/icon";
import {MatTooltip} from "@angular/material/tooltip";
import {Sx2Component} from "./sx2/sx2.component";
import {Sx1Component} from "./sx1/sx1.component";
import {BusSubscription} from "../../../shared/websocket/bus.subscription";
import {TrainProgrammerService} from "../../../shared/train-programmer.service";

@Component({
  selector: 'app-train-programmer',
  imports: [
    MatTabGroup,
    MatTab,
    Sx2Component,
    Sx1Component,
    MatIconButton,
    MatButton,
    MatIcon,
    MatTooltip
  ],
  templateUrl: './train-programmer.component.html',
  styleUrl: './train-programmer.component.css',
})
export class TrainProgrammerComponent implements OnDestroy {

  private busSubscription = inject(BusSubscription);
  private trainProgrammerService = inject(TrainProgrammerService);
  readonly railVoltageEnabled = this.busSubscription.railVoltage;
  readonly programmerMode = this.busSubscription.programmerMode;

  /** Firmware version of the FCC, `null` until it was read. */
  readonly firmwareVersion = signal<string | null>(null);

  onReadFirmwareVersion() {
    this.trainProgrammerService.readFirmwareVersion()
      .subscribe(version => this.firmwareVersion.set(version.version));
  }

  onLeaveProgrammerMode() {
    this.trainProgrammerService.leave().subscribe();
  }

  ngOnDestroy() {
    // not in the tabs: switching between the formats must keep the programmer mode
    this.trainProgrammerService.leave().subscribe();
  }

}
