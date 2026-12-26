import {
  ChangeDetectionStrategy,
  ChangeDetectorRef,
  Component,
  computed,
  ElementRef,
  inject,
  input,
  output,
  ViewChild
} from '@angular/core';
import {takeUntilDestroyed} from '@angular/core/rxjs-interop';
import {EMPTY, merge, Subject} from 'rxjs';
import {startWith, switchMap, tap} from 'rxjs/operators';
import {TrackComponentBuilder} from "./track-builder/track-component-builder";
import {AbstractTrackComponentBuilder} from "./track-builder/abstract-track-component-builder";
import {TrackSubscription} from "../../../shared/websocket/track.subscription";
import {AbstractTrackPart, TrackPartStateEvent, TrainInBlockEvent} from "../../../../shared/openapi-gen";
import {TrackElement} from "./track-element";
import {TrackService} from "../../../shared/track.service";
import {DeviceService} from "../../../shared/device.service";

@Component({
  selector: 'app-track-viewer-svg',
  templateUrl: './track-viewer-svg.component.html',
  styleUrl: './track-viewer-svg.component.css',
  standalone: true,
  imports: [],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class TrackViewerSvgComponent {

  @ViewChild('container', {static: true}) private _container!: ElementRef<HTMLDivElement>;
  @ViewChild('svgContentContainer', {static: true}) private _svgContentContainer!: ElementRef<SVGElement>;

  get container(): ElementRef<HTMLDivElement> {
    return this._container;
  }

  overrideIsConnected = input(false);
  overrideUseEvents = input(true);
  trackPartClicked = output<TrackElement<any>>();
  trackPartsReady = output<TrackElement<any>[]>();

  private trackComponentBuilder = inject(TrackComponentBuilder);
  private cdr = inject(ChangeDetectorRef);
  private trackService = inject(TrackService);
  private trackSubscription = inject(TrackSubscription);
  private deviceService = inject(DeviceService);

  private loadedTrackParts: TrackElement<TrackPartStateEvent>[] = [];
  private reload$ = new Subject<void>();

  svgWidth = 0;
  svgHeight = 0;
  tileSize = AbstractTrackComponentBuilder.TILE;

  protected isConnected = computed(() =>
    this.overrideIsConnected() ? true : this.deviceService.isConnected());

  constructor() {
    merge(this.reload$, this.trackSubscription.trackChanged(), this.trackSubscription.trackPartDataChangedEvent()).pipe(
      startWith(null),
      switchMap(() => this.trackService.fetchTrackParts()),
      this.applySafely(elements => this.loadTrack(elements)),
      // subscribe again after each load to get the current states replayed for the new elements
      switchMap(() => this.overrideUseEvents() ? this.applyStateEvents() : EMPTY),
      takeUntilDestroyed()
    ).subscribe();
  }

  public reloadTrack() {
    this.reload$.next();
  }

  private loadTrack(elements: AbstractTrackPart[]) {
    console.log("load track");
    this._svgContentContainer.nativeElement.replaceChildren();
    this.loadedTrackParts = [];

    elements
      .map(trackPart => this.buildTrackPartElement(trackPart))
      .forEach(e => this.addTrackPart(e));

    this.updateTrackDimension(elements);
    this.cdr.markForCheck();
    this.trackPartsReady.emit(this.loadedTrackParts);
    console.log("load finished");
  }

  private applyStateEvents() {
    return merge(
      this.trackSubscription.trackPartState().pipe(
        this.applySafely(event => this.consumeTrackEvent(event, event.trackPartId!))),
      this.trackSubscription.signalFunctionState().pipe(
        this.applySafely(event => this.consumeTrackEvent(event, event.signalId!))),
      this.trackSubscription.trackPartBlock().pipe(
        this.applySafely(event => this.consumeTrackEvent(event, event.trackPartId!))),
      this.trackSubscription.trainInBlockEvent().pipe(
        this.applySafely(event => this.updateTrainInBlock(event)))
    );
  }

  /** An error in the stream would end all subscriptions, so a failed update must only affect its own value. */
  private applySafely<T>(apply: (value: T) => void) {
    return tap<T>(value => {
      try {
        apply(value);
      } catch (error) {
        console.error('failed to update track', value, error);
      }
    });
  }

  private updateTrainInBlock(event: TrainInBlockEvent) {
    const trackElement = this.loadedTrackParts.find(
      trackElement => trackElement.trackPart.id === event.trackPartId);
    if (!trackElement) return;

    this.trackComponentBuilder.update(trackElement.trackPart, event);
  }

  private buildTrackPartElement<E extends TrackPartStateEvent>(trackPart: AbstractTrackPart, event: E | null = null) {
    let element = this.trackComponentBuilder.build(trackPart, event);
    let trackEvent: TrackElement<TrackPartStateEvent> = {trackPart: trackPart, svgElement: element, lastEvent: event};
    this.loadedTrackParts.push(trackEvent);

    element.addEventListener("click", () => {
      if (this.isConnected()) {
        this.trackPartClicked.emit(trackEvent);
      }
    });
    return element;
  }

  private consumeTrackEvent(event: any, trackPartId: number) {
    let trackElement = this.loadedTrackParts.find(
      trackElement => trackElement.trackPart.id === trackPartId);
    if (!trackElement) return;

    this.removeTrackPart(trackElement);
    let element = this.buildTrackPartElement(trackElement?.trackPart!, event);
    this.addTrackPart(element);
  }

  private updateTrackDimension(elements: AbstractTrackPart[]) {
    const {maxX, maxY} = elements.reduce(
      (acc, el) => {
        const pos = el.gridPosition;
        if (pos?.x != null && pos?.y != null) {
          acc.maxX = Math.max(acc.maxX, pos.x);
          acc.maxY = Math.max(acc.maxY, pos.y);
        }
        return acc;
      },
      {maxX: 0, maxY: 0}
    );

    this.svgWidth = (maxX + 2) * this.tileSize;
    this.svgHeight = (maxY + 2) * this.tileSize;
  }

  private addTrackPart(e: Element) {
    this._svgContentContainer.nativeElement.appendChild(e);
  }

  private removeTrackPart(trackElement: TrackElement<TrackPartStateEvent>) {
    this.loadedTrackParts = this.loadedTrackParts.filter(e => e.trackPart.id !== trackElement.trackPart.id);
    this._svgContentContainer.nativeElement.removeChild(trackElement.svgElement);
  }

  protected generatePath(size: number): string {
    return `M ${size} 0 L ${size} ${size} L 0 ${size}`;
  }

  repaintTrackPart($event: TrackElement<any>) {
    this.removeTrackPart($event);
    this.addTrackPart(this.buildTrackPartElement($event.trackPart));
  }

  addNewTrackPart($event: TrackElement<any>) {
    let element = this.buildTrackPartElement($event.trackPart);
    this.addTrackPart(element);
    return element;
  }
}
