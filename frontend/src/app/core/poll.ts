import { DestroyRef, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { EMPTY, Observable, catchError, exhaustMap, timer } from 'rxjs';

/**
 * Repeats a request until the component is destroyed. Claims change in the background, so
 * screens refresh themselves. Server-sent events would replace this without touching the pages.
 */
export function poll<T>(load: () => Observable<T>, onData: (data: T) => void,
                        onError: (e: any) => void = () => {}, everyMs = 5000) {
  timer(0, everyMs).pipe(
    exhaustMap(() => load().pipe(catchError((e) => { onError(e); return EMPTY; }))),
    takeUntilDestroyed(inject(DestroyRef)),
  ).subscribe(onData);
}
