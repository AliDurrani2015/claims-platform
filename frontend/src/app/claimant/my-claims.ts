import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Api } from '../core/api';
import { errorText } from '../core/auth';
import { Claim } from '../core/models';
import { poll } from '../core/poll';
import { StatusBadge } from '../shared/status-badge';

@Component({
  selector: 'app-my-claims',
  imports: [RouterLink, StatusBadge, DatePipe, DecimalPipe],
  template: `
    <div class="title"><h1>My claims</h1><a class="button" routerLink="/claims/new">Report an incident</a></div>
    @if (error()) { <p class="error" role="alert">{{ error() }}</p> }
    @for (c of claims(); track c.id) {
      <a class="card claim" [routerLink]="['/claims', c.id]">
        <div class="title"><strong>{{ c.reference }}</strong><app-status [status]="c.status" /></div>
        <p>{{ c.description }}</p>
        <small>Incident on {{ c.incidentDate | date: 'd MMM y' }}. You estimated {{ c.currency }} {{ c.estimatedAmount | number }}.</small>
        @if (c.openQuestion) { <p class="notice">We need something from you. Open this claim to reply.</p> }
      </a>
    } @empty {
      @if (loaded()) { <p class="card">You have no claims yet.</p> }
    }`,
})
export class MyClaims {
  private readonly api = inject(Api);
  readonly claims = signal<Claim[]>([]);
  readonly loaded = signal(false);
  readonly error = signal('');

  constructor() {
    poll(() => this.api.myClaims(),
      (c) => { this.claims.set(c); this.loaded.set(true); this.error.set(''); },
      (e) => this.error.set(errorText(e)));
  }
}
