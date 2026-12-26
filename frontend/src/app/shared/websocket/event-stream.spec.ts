import {describe, expect, it} from 'vitest';
import {EventStream} from './event-stream';

describe('EventStream', () => {
  function replayed(stream: EventStream): any[] {
    const result: any[] = [];
    stream.asObservable().subscribe(e => result.push(e)).unsubscribe();
    return result;
  }

  it('keeps the state of a rarely changed entity', () => {
    const stream = new EventStream(true);
    stream.next({cacheKey: 'a', value: 1});
    for (let i = 0; i < 2000; i++) {
      stream.next({cacheKey: 'b', value: i});
    }

    expect(replayed(stream).map(e => e.value)).toEqual([1, 1999]);
  });

  it('replays in the order of the last changes', () => {
    const stream = new EventStream(true);
    stream.next({cacheKey: 'a', value: 1});
    stream.next({cacheKey: 'b', value: 2});
    stream.next({cacheKey: 'a', value: 3});

    expect(replayed(stream).map(e => e.value)).toEqual([2, 3]);
  });

  it('replays only the last event without replay', () => {
    const stream = new EventStream(false);
    stream.next({cacheKey: 'a', value: 1});
    stream.next({cacheKey: 'b', value: 2});

    expect(replayed(stream).map(e => e.value)).toEqual([2]);
  });
});
