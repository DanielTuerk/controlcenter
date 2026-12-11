import {Component, inject, signal} from '@angular/core';
import {MatButton} from "@angular/material/button";
import {MatCard, MatCardContent, MatCardFooter, MatCardHeader, MatCardTitle} from "@angular/material/card";
import {MatCheckbox} from "@angular/material/checkbox";
import {MatFormField, MatInput} from "@angular/material/input";
import {FormsModule} from "@angular/forms";
import {TrainProgrammerService} from "../../../../shared/train-programmer.service";
import {MatOption, MatSelect} from "@angular/material/select";
import {MatProgressSpinner} from "@angular/material/progress-spinner";
import {Observable} from "rxjs";
import {finalize} from "rxjs/operators";
import {ProgrammerFormat, Sx1AuxChannel, Sx1ExtendedTrainDto, Sx1TrainDto} from "../../../../../shared/openapi-gen";

@Component({
  selector: 'app-sx1',
  imports: [
    MatButton,
    MatCard,
    MatCardContent,
    MatCardFooter,
    MatCardHeader,
    MatCardTitle,
    MatCheckbox,
    MatFormField,
    MatInput,
    MatOption,
    MatProgressSpinner,
    MatSelect,
    FormsModule
  ],
  templateUrl: './sx1.component.html',
  styleUrl: './sx1.component.css',
})
export class Sx1Component {
  private trainProgrammerService = inject(TrainProgrammerService);
  sx1Data = signal<Sx1TrainDto>({type:ProgrammerFormat.Sx1});
  sx1ExtendedData = signal<Sx1ExtendedTrainDto>({type:ProgrammerFormat.Sx1Extended});

  protected readonly auxChannels: { value: Sx1AuxChannel, label: string }[] = [
    {value: Sx1AuxChannel.None, label: 'no auxiliary channel'},
    {value: Sx1AuxChannel.AuxWithoutMapping, label: 'auxiliary channel, without function mapping'},
    {value: Sx1AuxChannel.AuxWithMapping, label: 'auxiliary channel, with function mapping'},
    {value: Sx1AuxChannel.MappingWithoutAux, label: 'function mapping, no auxiliary channel (requires AFB)'},
  ];

  /** `true` while the FCC works on a command, reading the advanced settings takes about 10 seconds. */
  protected readonly busy = signal(false);

  private run<T>(command: Observable<T>, next: (value: T) => void = () => {
  }) {
    this.busy.set(true);
    command.pipe(finalize(() => this.busy.set(false))).subscribe(next);
  }

  protected updateSx1Base(changes: Partial<Sx1TrainDto>) {
    this.sx1Data.update(data => ({...data, ...changes}));
  }

  protected updateSx1Extended(changes: Partial<Sx1ExtendedTrainDto>) {
    this.sx1ExtendedData.update(data => ({...data, ...changes}));
  }

  protected readSx1Base() {
    this.run(this.trainProgrammerService.read(ProgrammerFormat.Sx1), data => {
      this.sx1Data.set(data as Sx1TrainDto);
    });
  }

  protected writeSx1Base() {
    this.run(this.trainProgrammerService.write(ProgrammerFormat.Sx1, this.sx1Data()));
  }

  protected readSx1Extended() {
    this.run(this.trainProgrammerService.read(ProgrammerFormat.Sx1Extended), data => {
      this.sx1ExtendedData.set(data as Sx1ExtendedTrainDto);
    });
  }

  protected writeSx1Extended() {
    this.run(this.trainProgrammerService.write(ProgrammerFormat.Sx1Extended, this.sx1ExtendedData()));
  }
}
