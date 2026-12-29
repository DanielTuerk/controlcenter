import {TrackPartStateEvent, Uncoupler} from "../../../../../../shared/openapi-gen";
import {AbstractTrackComponentBuilder} from "../abstract-track-component-builder";
import {StraightBuilder} from "./straight";

export class UncouplerBuilder extends StraightBuilder<Uncoupler> {

  override doBuild(trackPart: Uncoupler, x: number, y: number, event: TrackPartStateEvent | null = null): Element {
    const group = this.createElement('g');
    group.appendChild(super.doBuild(trackPart, x, y, event));

    const cssClass = event !== null && event.state ? 'tv-uncoupler tv-on' : 'tv-uncoupler';
    const bars = this.createElement('g');
    bars.appendChild(this.rect(x + 6, y + 6, 14, 3, 1.5, cssClass));
    bars.appendChild(this.rect(x + 6, y + 17, 14, 3, 1.5, cssClass));
    if (trackPart.direction === 'VERTICAL') {
      const half = AbstractTrackComponentBuilder.TILE / 2;
      bars.setAttribute('transform', `rotate(90 ${x + half} ${y + half})`);
    }
    group.appendChild(bars);

    return group;
  }

}
