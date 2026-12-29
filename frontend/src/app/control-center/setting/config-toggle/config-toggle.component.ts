import {ChangeDetectionStrategy, Component, effect, inject, input, signal} from '@angular/core';
import {MatSlideToggle, MatSlideToggleChange} from "@angular/material/slide-toggle";
import {take} from "rxjs/operators";
import {ConfigService} from "../../../shared/config.service";

/** Switch for a config value which is either 'true' or 'false'. */
@Component({
  selector: 'app-config-toggle',
  imports: [MatSlideToggle],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <mat-slide-toggle [checked]="checked()" (change)="save($event)">{{ label() }}</mat-slide-toggle>
  `
})
export class ConfigToggleComponent {
  private configService = inject(ConfigService);

  configKey = input.required<string>();
  label = input('');

  protected checked = signal(false);

  constructor() {
    effect(() => {
      const key = this.configKey();
      if (!key) return;
      this.configService.loadConfigValue(key)
        .pipe(take(1))
        .subscribe(value => this.checked.set(value === 'true'));
    });
  }

  protected save(change: MatSlideToggleChange) {
    this.checked.set(change.checked);
    this.configService.saveConfigValue(this.configKey(), String(change.checked)).subscribe();
  }
}
