import {Curve, TrackPartStateEvent} from "../../../../../../shared/openapi-gen";
import {AbstractTrackComponentBuilder, Port} from "../abstract-track-component-builder";

export class CurveBuilder extends AbstractTrackComponentBuilder<Curve, TrackPartStateEvent, TrackPartStateEvent> {
  override update(trackPart: Curve, event: TrackPartStateEvent): void {
    throw new Error("Method not implemented.");
  }

  doBuild(trackPart: Curve, x: number, y: number, event: TrackPartStateEvent | null = null): Element {
    const [from, to] = this.ports(trackPart);
    return this.trackPath(x, y, from, to);
  }

  private ports(trackPart: Curve): [Port, Port] {
    switch (trackPart.direction) {
      case 'BOTTOM_RIGHT':
        return ['S', 'E'];
      case 'BOTTOM_LEFT':
        return ['W', 'S'];
      case 'TOP_LEFT':
        return ['N', 'W'];
      case 'TOP_RIGHT':
        return ['N', 'E'];
      default:
        throw Error(`invalid direction value: ${trackPart.direction}`);
    }
  }

}
