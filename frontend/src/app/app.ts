import { DatePipe } from '@angular/common';
import { Component, effect, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { EMPTY, filter } from 'rxjs';
import { Api } from './core/api';
import { Auth } from './core/auth';
import { Notification } from './core/models';
import { poll } from './core/poll';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, DatePipe],
  template: `
    @if (auth.session(); as s) {
      <header>
        <strong>Claims Platform</strong>
        <nav>
          @if (s.role === 'CLAIMANT') {
            <a routerLink="/claims" routerLinkActive="on" [routerLinkActiveOptions]="{ exact: true }">My claims</a>
            <a routerLink="/claims/new" routerLinkActive="on">Report an incident</a>
          } @else {
            <a routerLink="/staff" routerLinkActive="on" [routerLinkActiveOptions]="{ exact: true }">Claims</a>
            <a routerLink="/staff/workload" routerLinkActive="on">Workload</a>
          }
        </nav>
        <details class="bell">
          <summary>Notifications ({{ notifications().length }})</summary>
          <div class="panel">
            @for (n of notifications(); track n.id) {
              <a [routerLink]="[s.role === 'CLAIMANT' ? '/claims' : '/staff/claims', n.claimId]">
                {{ n.message }}<small>{{ n.createdAt | date: 'd MMM, HH:mm' }}</small>
              </a>
            } @empty { <p>Nothing yet.</p> }
          </div>
        </details>
        <span class="who">{{ s.username }}{{ s.market ? ' · ' + s.market : '' }}</span>
        <button class="link" (click)="auth.logout()">Sign out</button>
      </header>
    }
    <main><router-outlet /></main>`,
})
export class App {
  readonly auth = inject(Auth);
  private readonly api = inject(Api);
  readonly notifications = signal<Notification[]>([]);

  constructor() {
    // Clear at once when the user changes, so nobody sees the previous user's messages
    effect(() => { this.auth.session(); this.notifications.set([]); });
    poll(
      () => {
        const asked = this.auth.session();
        // Drop a late answer that belongs to the user who has just signed out
        return asked ? this.api.notifications().pipe(filter(() => asked === this.auth.session())) : EMPTY;
      },
      (n) => this.notifications.set(n), undefined, 3000,
    );
  }
}
