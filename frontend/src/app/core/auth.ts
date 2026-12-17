import { HttpClient, HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { CanActivateFn, CanMatchFn, Router } from '@angular/router';
import { catchError, tap, throwError } from 'rxjs';
import { Role, Session } from './models';

const KEY = 'claims.session';

@Injectable({ providedIn: 'root' })
export class Auth {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  // sessionStorage: survives a refresh, gone when the tab closes
  readonly session = signal<Session | null>(JSON.parse(sessionStorage.getItem(KEY) ?? 'null'));
  readonly home = computed(() => {
    const s = this.session();
    return !s ? '/login' : s.role === 'CLAIMANT' ? '/claims' : '/staff';
  });

  login(username: string, password: string) {
    return this.http.post<Session>('/api/auth/login', { username, password }).pipe(
      tap((s) => {
        sessionStorage.setItem(KEY, JSON.stringify(s));
        this.session.set(s);
        this.router.navigateByUrl(this.home());
      }),
    );
  }

  logout() {
    sessionStorage.removeItem(KEY);
    this.session.set(null);
    this.router.navigateByUrl('/login');
  }
}

/** Adds the token to every call and signs out when the server says it has expired. */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(Auth);
  const token = auth.session()?.token;
  const request = token ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : req;
  return next(request).pipe(
    catchError((e: HttpErrorResponse) => {
      if (e.status === 401 && token) auth.logout();
      return throwError(() => e);
    }),
  );
};

export function roleGuard(...roles: Role[]): CanMatchFn {
  return () => {
    const role = inject(Auth).session()?.role;
    return role !== undefined && roles.includes(role);
  };
}

export const homeRedirect: CanActivateFn = () => inject(Router).parseUrl(inject(Auth).home());

/** The readable message from the backend's problem-details body. */
export function errorText(e: HttpErrorResponse): string {
  if (e.status === 0 || e.status === 502 || e.status === 504) return 'Cannot reach the server. Is the backend running?';
  return e.error?.detail ?? 'Something went wrong. Please try again.';
}
