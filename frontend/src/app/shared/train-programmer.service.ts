import {inject, Injectable} from "@angular/core";
import {HttpClient, HttpErrorResponse} from "@angular/common/http";
import {SnackBar} from "../control-center/common/snack-bar.component";
import {EMPTY, Observable} from "rxjs";
import {catchError} from "rxjs/operators";
import {
  FirmwareVersionDto,
  ProgrammerFormat,
  Sx2ParameterDto,
  Sx2ValueDto,
  TrainProgrammerDto
} from "../../shared/openapi-gen";

@Injectable({
  providedIn: 'root',
})
export class TrainProgrammerService {

  private snackBar = inject(SnackBar);

  private httpClient = inject(HttpClient);

  read(format: ProgrammerFormat): Observable<TrainProgrammerDto> {
    return this.httpClient.get<TrainProgrammerDto>('/api/train-programmer/' + format)
      .pipe(
        catchError((err: HttpErrorResponse) => {
          this.snackBar.showError(`can't read ${format} data: ${err.error}`);
          return EMPTY
        })
      );
  }

  write(format: ProgrammerFormat, dto: TrainProgrammerDto) {
    return this.httpClient.put('/api/train-programmer/' + format, dto)
      .pipe(
        catchError((err: HttpErrorResponse) => {
          this.snackBar.showError(`can't write ${format} data: ${err.error}`);
          return EMPTY
        })
      )
  }

  readSx2(parameter: number): Observable<Sx2ParameterDto> {
    return this.httpClient.get<Sx2ParameterDto>('/api/train-programmer/sx2/' + parameter)
      .pipe(
        catchError((err: HttpErrorResponse) => {
          this.snackBar.showError(`can't read SX2 parameter ${parameter}: ${err.error}`);
          return EMPTY
        })
      );
  }

  writeSx2(parameter: number, value: number) {
    const dto: Sx2ValueDto = {value};
    return this.httpClient.put('/api/train-programmer/sx2/' + parameter, dto)
      .pipe(
        catchError((err: HttpErrorResponse) => {
          this.snackBar.showError(`can't write SX2 parameter ${parameter}: ${err.error}`);
          return EMPTY
        })
      )
  }

  readFirmwareVersion(): Observable<FirmwareVersionDto> {
    return this.httpClient.get<FirmwareVersionDto>('/api/train-programmer/firmware-version')
      .pipe(
        catchError((err: HttpErrorResponse) => {
          this.snackBar.showError(`can't read the firmware version of the FCC: ${err.error}`);
          return EMPTY
        })
      );
  }

  leave() {
    return this.httpClient.delete('/api/train-programmer/mode')
      .pipe(
        catchError((err: HttpErrorResponse) => {
          this.snackBar.showError(`can't leave the programmer mode: ${err.error}. Retry, or disconnect and power cycle the FCC.`);
          return EMPTY
        })
      )
  }

}
