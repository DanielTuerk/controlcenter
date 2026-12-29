import {
  BlockStraight,
  DIRECTION,
  DRIVINGDIRECTION1,
  TrackPartBlockEvent,
  TrackPartStateEvent,
  TrainInBlockEvent
} from "../../../../../../shared/openapi-gen";
import {AbstractTrackComponentBuilder} from "../abstract-track-component-builder";
import {TrainService} from "../../../../../shared/train.service";

interface TrainOnBlock {
  name: string;
  backward: boolean;
}

export class BlockStraightBuilder extends AbstractTrackComponentBuilder<BlockStraight, TrackPartStateEvent, TrainInBlockEvent> {
  private trainService: TrainService;

  /** Trains (by address) on a block straight (by id), the last one is shown. */
  private trainOnBlocks = new Map<number, Map<number, TrainOnBlock>>();

  constructor(trainService: TrainService) {
    super();
    this.trainService = trainService;
  }

  update(trackPart: BlockStraight, event: TrainInBlockEvent) {
    let train = this.trainService.cachedTrainByAddress(event.trainAddress!);
    const trains = this.trainOnBlocks.get(trackPart.id!) ?? new Map<number, TrainOnBlock>();
    this.trainOnBlocks.set(trackPart.id!, trains);
    trains.delete(event.trainAddress!);
    if (event.enter) {
      trains.set(event.trainAddress!, {
        name: train ? train.name ?? `(${train.address})` : 'n.A.',
        backward: event.trainDirection === DRIVINGDIRECTION1.Backward
      });
    }

    const text = document.getElementById(this.textId(trackPart)) as SVGTextElement | null;
    const direction = document.getElementById(this.directionId(trackPart)) as SVGElement | null;
    if (text && direction) {
      this.showTrain(trackPart, text, direction);
    }
  }

  doBuild(trackPart: BlockStraight, x: number, y: number, event: TrackPartBlockEvent | null = null): Element {
    const blockSize = this.calcBlockSize(trackPart);
    const half = AbstractTrackComponentBuilder.TILE / 2;

    if (!event?.occupied) {
      this.trainOnBlocks.delete(trackPart.id!);
    }

    // built horizontally, a vertical block is rotated around the center of its first tile
    const group = this.createElement('g');
    if (trackPart.direction === DIRECTION.Vertical) {
      group.setAttribute('transform', `rotate(90 ${x + half} ${y + half})`);
    }

    const track = this.createElement('path');
    track.setAttribute('d', `M ${x} ${y + half} h ${blockSize}`);
    track.setAttribute('class', 'tv-track');
    group.appendChild(track);

    // the click area is larger than the visible block
    const hitArea = this.rect(x, y + 2, blockSize, AbstractTrackComponentBuilder.TILE - 4, 0, '');
    hitArea.setAttribute('fill', 'transparent');
    group.appendChild(hitArea);

    group.appendChild(this.rect(x + 3, y + 4, blockSize - 6, 18, 9,
      this.stateClass(event)));

    const text = this.createElement('text') as SVGTextElement;
    text.setAttribute('x', `${x + blockSize / 2}`);
    text.setAttribute('y', `${y + half + 3.7}`);
    text.setAttribute('class', 'tv-block-text');
    text.id = this.textId(trackPart);
    group.appendChild(text);

    const direction = this.createElement('path');
    direction.setAttribute('class', 'tv-block-direction');
    direction.id = this.directionId(trackPart);
    group.appendChild(direction);

    this.showTrain(trackPart, text, direction);

    return group;
  }

  private stateClass(event: TrackPartBlockEvent | null) {
    if (!event) {
      return 'tv-block';
    }
    return event.occupied ? 'tv-block tv-occupied' : 'tv-block tv-free';
  }

  private showTrain(trackPart: BlockStraight, text: SVGTextElement, direction: SVGElement) {
    const train = [...this.trainOnBlocks.get(trackPart.id!)?.values() ?? []].pop();
    const blockSize = this.calcBlockSize(trackPart);
    // short blocks have no space for the separate direction arrow
    const isShort = blockSize < 3 * AbstractTrackComponentBuilder.TILE;

    text.textContent = !train ? '' : isShort ? `${train.backward ? '‹' : '›'} ${train.name}` : train.name;
    direction.setAttribute('d', !train || isShort ? '' : this.directionPath(trackPart, train.backward));

    requestAnimationFrame(() => {
      // do it after rendering to receive the calculated text length
      this.truncateSvgText(text, isShort ? blockSize - 8 : blockSize - 40);
    });
  }

  /** Arrow at the end of the block the train is heading to. */
  private directionPath(trackPart: BlockStraight, backward: boolean) {
    const x = trackPart.gridPosition!.x! * AbstractTrackComponentBuilder.TILE;
    const y = trackPart.gridPosition!.y! * AbstractTrackComponentBuilder.TILE;
    const sign = backward ? -1 : 1;
    const arrowX = backward ? x + 14 : x + this.calcBlockSize(trackPart) - 14;
    return `M ${arrowX - 2 * sign} ${y + 9} l ${4 * sign} 4 l ${-4 * sign} 4`;
  }

  private textId(trackPart: BlockStraight) {
    return `track-part-${trackPart.id}-feedback-text`;
  }

  private directionId(trackPart: BlockStraight) {
    return `track-part-${trackPart.id}-feedback-direction`;
  }

  private calcBlockSize(trackPart: BlockStraight) {
    return trackPart.blockLength !== undefined
      ? AbstractTrackComponentBuilder.TILE * trackPart.blockLength
      : AbstractTrackComponentBuilder.TILE;
  }

  private truncateSvgText(
    textElement: SVGTextElement,
    maxWidthPx: number
  ): void {
    if (textElement.getComputedTextLength() <= maxWidthPx) {
      return;
    }

    let truncated = textElement.textContent ?? '';

    while (truncated.length > 0) {
      truncated = truncated.slice(0, -1);
      textElement.textContent = truncated;

      if (textElement.getComputedTextLength() <= maxWidthPx) {
        return;
      }
    }

    textElement.textContent = '';
  }

}
