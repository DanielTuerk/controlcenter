import {Injectable, NgZone} from '@angular/core';
import {delay, Observable, of, Subject} from 'rxjs';
import {startWith} from 'rxjs/operators';
import {EventStream} from './event-stream';

@Injectable({providedIn: 'root'})
export class WebSocketService {
  // derive from the page origin so remote access (e.g. browser on desktop, backend on
  // raspberry pi) connects to the right host; in dev mode the ng serve proxy forwards
  // /websocket to the backend (see proxyconfig.json)
  private URL = `${window.location.protocol === 'https:' ? 'wss:' : 'ws:'}//${window.location.host}/websocket`;
  private socket!: WebSocket;
  private subscriptions = new Map<string, EventStream>();
  private clientId?: string;
  private connected = new Subject<void>();

  constructor(private ngZone: NgZone) {
  }

  /**
   * Emits immediately and again on each connection to the backend. Use it to load data by REST, which would otherwise
   * be missing if the page was opened while the backend was (re)starting.
   */
  onStartAndConnect(): Observable<void> {
    return this.connected.pipe(startWith(undefined));
  }

  registerEventAndConsume<T>(eventKey: string, replay: boolean): Observable<T> {
    if (!this.subscriptions.has(eventKey)) {
      this.subscriptions.set(eventKey, new EventStream(replay));
    }
    return this.consumeEvent<T>(eventKey);
  }

  private consumeEvent<T>(eventKey: string): Observable<T> {
    if (!this.subscriptions.has(eventKey)) {
      throw new Error(`no event registered for: ${eventKey}`)
    }
    return this.subscriptions.get(eventKey)!.asObservable<T>();
  }

  connect(): void {
    this.socket = new WebSocket(this.URL);

    this.socket.onopen = () => {
      console.log('WebSocket connected');
      this.ngZone.run(() => this.connected.next());
    };

    this.socket.onclose = () => {
      console.log('WebSocket disconnected');
      of(null).pipe(delay(5000)).subscribe(() => {
        console.log('try reconnecting...');
        this.connect()
      });
    };

    this.socket.onerror = (err) => console.log('WebSocket error', err);

    this.socket.onmessage = (event) => {
      const [eventName, jsonString] = event.data.split(/:(.+)/);
      if (eventName === 'clientId') {
        this.clientId = jsonString.trim();
        // first message of a connection, the server sends all current states afterwards
        this.subscriptions.forEach(stream => stream.clearReplay());
        return;
      }

      const payload = JSON.parse(jsonString.trim());
      console.log('Event:', eventName, 'Payload:', payload);
      // fix the point in time on reception, a replayed event must not start its time to live again
      if ('ttlInMs' in payload) {
        payload.localExpiresAt = Date.now() + payload.ttlInMs;
      }
      // ensure we run inside Angular zone if UI updates depend on this
      this.ngZone.run(() => {
        if (!this.subscriptions.has(eventName)) {
          this.subscriptions.set(eventName, new EventStream('cacheKey' in payload));
        }
        this.subscriptions.get(eventName)!.next(payload);
      });
    };
  }

  // TODO optional cleanup helpers
  destroyEvent(eventKey: string) {
    const s = this.subscriptions.get(eventKey);
    if (s) {
      s.complete();
      this.subscriptions.delete(eventKey);
    }
  }

  getClientId() {
    if (!this.clientId) throw Error('no client id available')
    return this.clientId!;
  }
}
