import {defer, Observable, Subject} from 'rxjs';
import {startWith} from 'rxjs/operators';

/**
 * Stream of the events of one type. New subscribers receive the last events first: with replay the latest event of
 * each cache key (the current state of every entity, in the order of the last changes), otherwise only the last one.
 */
export class EventStream {
  private readonly events = new Subject<any>();
  private readonly latest = new Map<string, any>();

  constructor(private readonly replay: boolean) {
  }

  next(event: any): void {
    const key: string = (this.replay && event.cacheKey) || '';
    this.latest.delete(key);
    this.latest.set(key, event);
    this.events.next(event);
  }

  /** Forget the last events, e.g. because the server sends the current states again. */
  clearReplay(): void {
    if (this.replay) this.latest.clear();
  }

  asObservable<T>(): Observable<T> {
    return defer(() => this.events.pipe(startWith(...this.latest.values()))) as Observable<T>;
  }

  complete(): void {
    this.events.complete();
  }
}
