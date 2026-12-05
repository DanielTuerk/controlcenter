import {Component, inject, signal} from '@angular/core';
import {MatButton} from "@angular/material/button";
import {MatCard, MatCardContent, MatCardFooter, MatCardHeader, MatCardTitle} from "@angular/material/card";
import {MatCheckbox} from "@angular/material/checkbox";
import {MatFormField, MatInput} from "@angular/material/input";
import {FormsModule} from "@angular/forms";
import {TrainProgrammerService} from "../../../../shared/train-programmer.service";
import {ProgrammerFormat, Sx1ExtendedTrainDto, Sx1TrainDto} from "../../../../../shared/openapi-gen";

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
    FormsModule
  ],
  templateUrl: './sx1.component.html',
  styleUrl: './sx1.component.css',
})
export class Sx1Component {
  private trainProgrammerService = inject(TrainProgrammerService);
  sx1Data = signal<Sx1TrainDto>({type:ProgrammerFormat.Sx1});
  sx1ExtendedData = signal<Sx1ExtendedTrainDto>({type:ProgrammerFormat.Sx1Extended});

  protected updateSx1Base(changes: Partial<Sx1TrainDto>) {
    this.sx1Data.update(data => ({...data, ...changes}));
  }

  protected updateSx1Extended(changes: Partial<Sx1ExtendedTrainDto>) {
    this.sx1ExtendedData.update(data => ({...data, ...changes}));
  }

  protected readSx1Base() {
    this.trainProgrammerService.read(ProgrammerFormat.Sx1).subscribe(data => {
      this.sx1Data.set(data);
    });
  }

  protected writeSx1Base() {
    this.trainProgrammerService.write(ProgrammerFormat.Sx1, this.sx1Data()).subscribe();
  }

  protected readSx1Extended() {
    this.trainProgrammerService.read(ProgrammerFormat.Sx1Extended).subscribe(data => {
      this.sx1ExtendedData.set(data);
    });
  }

  protected writeSx1Extended() {
    this.trainProgrammerService.write(ProgrammerFormat.Sx1Extended, this.sx1ExtendedData()).subscribe();
  }
}
