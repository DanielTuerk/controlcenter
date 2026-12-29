import {AbstractTrackComponentBuilder, Port} from "../abstract-track-component-builder";
import {DIRECTION2, PRESENTATION, TrackPartStateEvent, Turnout} from "../../../../../../shared/openapi-gen";

export class TurnoutBuilder extends AbstractTrackComponentBuilder<Turnout, TrackPartStateEvent, TrackPartStateEvent> {

  override update(trackPart: Turnout, event: TrackPartStateEvent): void {
    throw new Error("Method not implemented.");
  }

  doBuild(trackPart: Turnout, x: number, y: number, event: TrackPartStateEvent | null = null): Element {
    const isLeft = trackPart.currentDirection === DIRECTION2.Left;
    const quarterTurns = this.calcDegreeValue(trackPart, isLeft) / 90;

    // ports of the not rotated turnout: the toe is where both branches start
    const toe = this.rotate(isLeft ? 'E' : 'W', quarterTurns);
    const straight = this.rotate(isLeft ? 'W' : 'E', quarterTurns);
    const diverging = this.rotate('S', quarterTurns);

    const isDiverging = event !== null && event.state;
    const active = isDiverging ? diverging : straight;
    const inactive = isDiverging ? straight : diverging;

    const group = this.createElement('g');
    group.appendChild(this.trackPath(x, y, toe, inactive, 'tv-track tv-inactive'));
    group.appendChild(this.trackPath(x, y, toe, active));
    return group;
  }

  private rotate(port: Port, quarterTurns: number): Port {
    const clockwise: Port[] = ['N', 'E', 'S', 'W'];
    return clockwise[(clockwise.indexOf(port) + quarterTurns) % clockwise.length];
  }

  private calcDegreeValue(trackPart: Turnout, isLeft: boolean) {
    switch (trackPart.currentPresentation) {
      case PRESENTATION.LeftToRight:
        return isLeft ? 180 : 0;
      case PRESENTATION.RightToLeft:
        return isLeft ? 0 : 180;
      case PRESENTATION.BottomToTop:
        return isLeft ? 270 : 90;
      case PRESENTATION.TopToBottom:
        return isLeft ? 90 : 270;
      default:
        throw Error(`invalid presentation value: ${trackPart.currentPresentation}`);
    }
  }

}
