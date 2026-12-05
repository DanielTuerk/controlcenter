import {inject, Injectable} from "@angular/core";
import {HttpClient, HttpErrorResponse} from "@angular/common/http";
import {SnackBar} from "../control-center/common/snack-bar.component";
import {EMPTY, Observable} from "rxjs";
import {catchError} from "rxjs/operators";
import {ProgrammerFormat, TrainProgrammerDto} from "../../shared/openapi-gen";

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
