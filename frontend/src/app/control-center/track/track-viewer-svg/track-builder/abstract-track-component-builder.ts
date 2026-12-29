import {AbstractTrackPart, TrackPartStateEvent} from "../../../../../shared/openapi-gen";

/** Middle of one of the four edges of a tile. */
export type Port = 'N' | 'E' | 'S' | 'W';

export abstract class AbstractTrackComponentBuilder<
  T extends AbstractTrackPart,
  E extends TrackPartStateEvent,
  U extends TrackPartStateEvent
> {
  private static SVG_NS = 'http://www.w3.org/2000/svg';

  public static TILE = 26;

  abstract update(trackPart: T, updateEvent: U): void;

  /** @param x left edge of the tile of the track part, @param y top edge of it */
  abstract doBuild(trackPart: T, x: number, y: number, event: E | null): Element;

  build(trackPart: T, event: E | null = null): Element {
    if (!trackPart.gridPosition || (trackPart.gridPosition.x == null || trackPart.gridPosition.y == null)) {
      throw new Error("no grid position for track part: " + JSON.stringify(trackPart));
    }
    const x = trackPart.gridPosition.x * AbstractTrackComponentBuilder.TILE;
    const y = trackPart.gridPosition.y * AbstractTrackComponentBuilder.TILE;

    // react to complete tile for the click events
    const group = this.createElement('g');
    group.appendChild(this.createInvisibleTileRect(x, y));
    group.appendChild(this.doBuild(trackPart, x, y, event));
    return group;
  }

  /** Track between two edges of the tile: a line for opposite edges, otherwise a curve. */
  protected trackPath(x: number, y: number, from: Port, to: Port, cssClass: string = 'tv-track'): SVGElement {
    const half = AbstractTrackComponentBuilder.TILE / 2;
    // slightly longer than the tile, otherwise a seam is visible between adjacent track parts when zoomed
    const end = half + 0.3;
    const offsets: Record<Port, [number, number]> = {N: [0, -end], E: [end, 0], S: [0, end], W: [-end, 0]};
    const cx = x + half;
    const cy = y + half;
    const [fromX, fromY] = offsets[from];
    const [toX, toY] = offsets[to];
    const isStraight = fromX + toX === 0 && fromY + toY === 0;

    const path = this.createElement('path');
    path.setAttribute('d', `M ${cx + fromX} ${cy + fromY} `
      + (isStraight ? 'L' : `Q ${cx} ${cy}`)
      + ` ${cx + toX} ${cy + toY}`);
    // to define dashes independent of the real length
    path.setAttribute('pathLength', '100');
    path.setAttribute('class', cssClass);
    return path;
  }

  protected rect(x: number, y: number, width: number, height: number, radius: number, cssClass: string): SVGElement {
    const rect = this.createElement('rect');
    rect.setAttribute('x', `${x}`);
    rect.setAttribute('y', `${y}`);
    rect.setAttribute('width', `${width}`);
    rect.setAttribute('height', `${height}`);
    rect.setAttribute('rx', `${radius}`);
    rect.setAttribute('class', cssClass);
    return rect;
  }

  protected createElement(qualifiedName: string): SVGElement {
    return <SVGElement>document.createElementNS(AbstractTrackComponentBuilder.SVG_NS, qualifiedName);
  }

  private createInvisibleTileRect(x: number, y: number) {
    const hitSize = AbstractTrackComponentBuilder.TILE - 2;
    const rect = this.rect(x + 1, y + 1, hitSize, hitSize, 0, '');
    rect.setAttribute('tileContainer', 'tileContainer');
    rect.setAttribute('fill', 'transparent');
    rect.style.pointerEvents = 'all';
    rect.style.cursor = 'pointer';
    return rect;
  }
}
