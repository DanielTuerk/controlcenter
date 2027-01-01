import {ChangeDetectionStrategy, Component, inject} from '@angular/core';
import {MatButton} from "@angular/material/button";
import {
  MAT_DIALOG_DATA,
  MatDialogActions,
  MatDialogClose,
  MatDialogContent,
  MatDialogTitle
} from "@angular/material/dialog";

export interface ActiveScenariosDialogData {
  /** names of the running scenarios */
  running: string[];
  /** names of the scenarios which are scheduled, but not running */
  scheduled: string[];
}

@Component({
  selector: 'app-active-scenarios-dialog',
  imports: [MatButton, MatDialogContent, MatDialogActions, MatDialogClose, MatDialogTitle],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './active-scenarios-dialog.component.html'
})
export class ActiveScenariosDialogComponent {
  readonly data = inject<ActiveScenariosDialogData>(MAT_DIALOG_DATA);
}
