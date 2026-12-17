import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Api } from '../core/api';
import { errorText } from '../core/auth';
import { Claim } from '../core/models';
import { poll } from '../core/poll';
import { History } from '../shared/history';
import { StatusBadge } from '../shared/status-badge';

@Component({
  selector: 'app-my-claim',
  imports: [FormsModule, StatusBadge, History, DatePipe, DecimalPipe],
  template: `
    @if (error()) { <p class="error" role="alert">{{ error() }}</p> }
    @if (claim(); as c) {
      <div class="title"><h1>{{ c.reference }}</h1><app-status [status]="c.status" /></div>
      @if (c.openQuestion) {
        <form class="card notice" (ngSubmit)="reply()">
          <h2>We need more information</h2>
          <p>{{ c.openQuestion }}</p>
          <label>Your answer <textarea rows="3" name="answer" [(ngModel)]="answer" maxlength="2000"></textarea></label>
          <button [disabled]="!answer.trim()">Send answer</button>
        </form>
      }
      @if (c.approvedAmount) {
        <p class="card good">Approved for <strong>{{ c.currency }} {{ c.approvedAmount | number: '1.2-2' }}</strong>.</p>
      }
      @if (c.rejectionReason) { <p class="card bad">This claim was not approved: {{ c.rejectionReason }}</p> }
      <section class="card">
        <p>{{ c.description }}</p>
        <dl>
          <dt>Policy</dt><dd>{{ c.policyNumber }}</dd>
          <dt>Incident date</dt><dd>{{ c.incidentDate | date: 'd MMM y' }}</dd>
          <dt>Your estimate</dt><dd>{{ c.currency }} {{ c.estimatedAmount | number: '1.2-2' }}</dd>
        </dl>
      </section>
      <section class="card"><app-history [items]="c.history" /></section>
    }`,
})
export class MyClaim {
  private readonly api = inject(Api);
  readonly id = input.required<string>(); // from the route
  readonly claim = signal<Claim | null>(null);
  readonly error = signal('');
  answer = '';

  constructor() {
    poll(() => this.api.myClaim(this.id()), (c) => this.claim.set(c), (e) => this.error.set(errorText(e)));
  }

  reply() {
    this.api.answer(this.id(), this.answer).subscribe({
      next: (c) => { this.claim.set(c); this.answer = ''; this.error.set(''); },
      error: (e) => this.error.set(errorText(e)),
    });
  }
}
