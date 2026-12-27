import {Component, computed, inject, signal} from '@angular/core';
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

/** Values of the SX1 form, the numbers are unknown until they are entered or read from the decoder. */
type Sx1Form = Partial<Sx1TrainDto> & Pick<Sx1TrainDto, 'type' | 'twoPartStop'>;
type Sx1ExtendedForm = Partial<Sx1ExtendedTrainDto> &
  Pick<Sx1ExtendedTrainDto, 'type' | 'swapRailConnection' | 'swapEngineConnection' | 'swapLightConnection' | 'afb'>;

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
  sx1Data = signal<Sx1Form>({type: ProgrammerFormat.Sx1, twoPartStop: false});
  sx1ExtendedData = signal<Sx1ExtendedForm>({
    type: ProgrammerFormat.Sx1Extended,
    swapRailConnection: false,
    swapEngineConnection: false,
    swapLightConnection: false,
    afb: false,
  });

  /** The data to write, `undefined` as long as a value is missing. */
  protected readonly sx1Write = computed<Sx1TrainDto | undefined>(() => {
    const {address, vmax, afb, pulseWidth, ...data} = this.sx1Data();
    return address != null && vmax != null && afb != null && pulseWidth != null
      ? {...data, address, vmax, afb, pulseWidth}
      : undefined;
  });
  protected readonly sx1ExtendedWrite = computed<Sx1ExtendedTrainDto | undefined>(() => {
    const {auxChannel, ruleVariant, ...data} = this.sx1ExtendedData();
    return auxChannel != null && ruleVariant != null ? {...data, auxChannel, ruleVariant} : undefined;
  });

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
    const data = this.sx1Write();
    if (data) {
      this.run(this.trainProgrammerService.write(ProgrammerFormat.Sx1, data));
    }
  }

  protected readSx1Extended() {
    this.run(this.trainProgrammerService.read(ProgrammerFormat.Sx1Extended), data => {
      this.sx1ExtendedData.set(data as Sx1ExtendedTrainDto);
    });
  }

  protected writeSx1Extended() {
    const data = this.sx1ExtendedWrite();
    if (data) {
      this.run(this.trainProgrammerService.write(ProgrammerFormat.Sx1Extended, data));
    }
  }
}
