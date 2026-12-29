import {Straight, TrackPartStateEvent} from "../../../../../../shared/openapi-gen";
import {AbstractTrackComponentBuilder} from "../abstract-track-component-builder";

export class StraightBuilder<T extends Straight> extends AbstractTrackComponentBuilder<T, TrackPartStateEvent, TrackPartStateEvent> {

  override update(trackPart: Straight, event: TrackPartStateEvent): void {
    throw new Error("Method not implemented.");
  }

  doBuild(trackPart: Straight, x: number, y: number, event: TrackPartStateEvent | null = null): Element {
    return trackPart.direction === 'VERTICAL'
      ? this.trackPath(x, y, 'N', 'S')
      : this.trackPath(x, y, 'W', 'E');
  }
}
