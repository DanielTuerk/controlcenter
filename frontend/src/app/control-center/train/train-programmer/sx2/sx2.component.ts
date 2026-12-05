import {Component, computed, inject, signal} from '@angular/core';
import {FormsModule} from "@angular/forms";
import {MatButton} from "@angular/material/button";
import {MatCard, MatCardContent, MatCardFooter, MatCardHeader, MatCardTitle} from "@angular/material/card";
import {MatFormField} from "@angular/material/form-field";
import {MatInput} from "@angular/material/input";
import {Observable} from "rxjs";
import {concatMap, finalize, map, tap} from "rxjs/operators";
import {TrainProgrammerService} from "../../../../shared/train-programmer.service";
import {SnackBar} from "../../../common/snack-bar.component";
import {SX2_PARAMETERS, Sx2Parameter} from "./sx2-parameters";

/** The address is split into two parameters. */
const ADDRESS_UNITS = 1;
const ADDRESS_HUNDREDS = 2;
/** Writing a key also changes the value of the parameter in the decoder. */
const DEPENDENT_PARAMETERS: Record<number, number> = {63: 75, 64: 85};

@Component({
  selector: 'app-sx2',
  imports: [
    FormsModule,
    MatButton,
    MatCard,
    MatCardContent,
    MatCardFooter,
    MatCardHeader,
    MatCardTitle,
    MatFormField,
    MatInput
  ],
  templateUrl: './sx2.component.html',
  styleUrl: './sx2.component.css',
})
export class Sx2Component {
  private trainProgrammerService = inject(TrainProgrammerService);
  private snackBar = inject(SnackBar);

  /** Only one command at a time, a command takes a while on the programming track. */
  readonly busy = signal(false);
  readonly address = signal<number | null>(null);
  readonly freeParameter = signal<number | null>(null);
  readonly freeValue = signal<number | null>(null);
  /** Values of the parameter list by parameter number, nothing is read before the user asks for it. */
  readonly values = signal<Record<number, number | null>>({});
  readonly filter = signal('');

  readonly parameters = computed(() => {
    const filter = this.filter().trim().toLowerCase();
    return SX2_PARAMETERS.filter(parameter =>
      `${this.formatNumber(parameter.par)} ${parameter.name}`.toLowerCase().includes(filter));
  });

  protected formatNumber(par: number) {
    return 'par' + String(par).padStart(3, '0');
  }

  protected isAddressValid() {
    return this.isInRange(this.address(), 1, 9999);
  }

  protected isFreeParameterValid() {
    return this.isInRange(this.freeParameter(), 1, 9999);
  }

  protected canWriteFree() {
    const par = this.freeParameter();
    const readOnly = SX2_PARAMETERS.some(parameter => parameter.par === par && parameter.readOnly);
    return this.isFreeParameterValid() && !readOnly && this.isInRange(this.freeValue(), 0, 255);
  }

  protected canWrite(parameter: Sx2Parameter) {
    return !parameter.readOnly
      && this.isInRange(this.values()[parameter.par], parameter.min!, parameter.max!);
  }

  protected updateValue(par: number, value: number | null) {
    this.values.update(values => ({...values, [par]: value}));
  }

  protected readAddress() {
    this.run(this.read(ADDRESS_UNITS).pipe(
      concatMap(units => this.read(ADDRESS_HUNDREDS).pipe(map(hundreds => hundreds * 100 + units)))
    ), address => this.address.set(address));
  }

  protected writeAddress() {
    const address = this.address()!;
    this.run(this.write(ADDRESS_UNITS, address % 100).pipe(
      concatMap(() => this.write(ADDRESS_HUNDREDS, Math.floor(address / 100)))
    ), () => {
      this.address.set(address);
      this.snackBar.showSuccess(`address ${address} written`);
    });
  }

  protected readFree() {
    this.run(this.read(this.freeParameter()!), value => this.freeValue.set(value));
  }

  protected writeFree() {
    this.writeParameter(this.freeParameter()!, this.freeValue()!);
  }

  protected readRow(par: number) {
    this.run(this.read(par));
  }

  protected writeRow(par: number) {
    this.writeParameter(par, this.values()[par]!);
  }

  private writeParameter(par: number, value: number) {
    this.run(this.write(par, value), () => this.snackBar.showSuccess(`${this.formatNumber(par)} written`));
  }

  private read(par: number): Observable<number> {
    return this.trainProgrammerService.readSx2(par).pipe(
      map(parameter => parameter.value),
      tap(value => this.updateValue(par, value))
    );
  }

  private write(par: number, value: number) {
    return this.trainProgrammerService.writeSx2(par, value).pipe(
      tap(() => {
        this.updateValue(par, value);
        if (par === ADDRESS_UNITS || par === ADDRESS_HUNDREDS) {
          this.address.set(null);
        }
        const dependent = DEPENDENT_PARAMETERS[par];
        if (dependent) {
          // outdated now, has to be read again
          this.updateValue(dependent, null);
        }
      })
    );
  }

  private run<T>(command: Observable<T>, onSuccess: (result: T) => void = () => {
  }) {
    this.busy.set(true);
    command.pipe(finalize(() => this.busy.set(false))).subscribe(onSuccess);
  }

  private isInRange(value: number | null | undefined, min: number, max: number) {
    return value != null && Number.isInteger(value) && value >= min && value <= max;
  }
}
