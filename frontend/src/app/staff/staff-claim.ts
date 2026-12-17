import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Api } from '../core/api';
import { Auth, errorText } from '../core/auth';
import { StaffClaim } from '../core/models';
import { poll } from '../core/poll';
import { History } from '../shared/history';
import { StatusBadge } from '../shared/status-badge';

@Component({
  selector: 'app-staff-claim',
  imports: [FormsModule, StatusBadge, History, DatePipe, DecimalPipe],
  template: `
    @if (error()) { <p class="error" role="alert">{{ error() }}</p> }
    @if (claim(); as c) {
      <div class="title"><h1>{{ c.reference }}</h1><app-status [status]="c.status" /></div>
      <div class="split">
        <div>
          <section class="card">
            <p>{{ c.description }}</p>
            <dl>
              <dt>Claimant</dt><dd>{{ c.claimant }}</dd>
              <dt>Policy</dt><dd>{{ c.policyNumber }}</dd>
              <dt>Incident date</dt><dd>{{ c.incidentDate | date: 'd MMM y' }}</dd>
              <dt>Officer</dt><dd>{{ c.assignedOfficer ?? 'Not assigned' }}</dd>
              @if (c.approvedBy) { <dt>Approved by</dt><dd>{{ c.approvedBy }}</dd> }
              <dt>Claimant's estimate</dt><dd>{{ c.currency }} {{ c.estimatedAmount | number: '1.2-2' }}</dd>
              <dt>Reserve</dt><dd>{{ c.reserveAmount === null ? 'Not set' : c.currency + ' ' + (c.reserveAmount | number: '1.2-2') }}</dd>
              <dt>Current exposure</dt><dd><strong>{{ c.currency }} {{ c.exposure | number: '1.2-2' }}</strong></dd>
            </dl>
          </section>
          <section class="card"><app-history [items]="c.history" /></section>
        </div>
        <section class="card actions">
          <h2>Next step</h2>
          @if (c.status === 'SUBMITTED') {
            <button (click)="act('pick-up')">Pick up this claim</button>
          } @else if (c.status === 'REJECTED' || c.status === 'SETTLED') {
            <p>This claim is closed.</p>
          } @else if (c.status === 'APPROVED') {
            <p>Approved for {{ c.currency }} {{ c.approvedAmount | number: '1.2-2' }}.</p>
            @if (canSettle()) {
              <button (click)="act('settle')">Mark as settled</button>
            } @else {
              <p class="notice">You approved this claim. Another officer or a manager must settle it.</p>
            }
          } @else if (!canAct()) {
            <p>{{ c.assignedOfficer }} is handling this claim.</p>
          } @else {
            <label>Amount ({{ c.currency }}) <input type="number" min="0.01" step="0.01" [(ngModel)]="amount"></label>
            <div class="row">
              <button class="secondary" [disabled]="!amount" (click)="act('reserve', { amount })">Set reserve</button>
              @if (c.status === 'UNDER_REVIEW') {
                <button [disabled]="!amount" (click)="act('approve', { amount })">Approve amount</button>
              }
            </div>
            <small>Officers can approve up to {{ c.currency }} {{ c.officerAuthority | number }}.
              Above that, a manager must approve.</small>
            @if (c.status === 'UNDER_REVIEW') {
              <hr>
              <label>Question or rejection reason <textarea rows="3" [(ngModel)]="text" maxlength="1000"></textarea></label>
              <div class="row">
                <button class="secondary" [disabled]="!text.trim()" (click)="act('request-information', { question: text })">Ask claimant</button>
                <button class="danger" [disabled]="!text.trim()" (click)="act('reject', { reason: text })">Reject claim</button>
              </div>
            } @else {
              <p class="notice">Waiting for the claimant to answer: “{{ c.openQuestion }}”</p>
            }
          }
        </section>
      </div>
    }`,
})
export class StaffClaimPage {
  private readonly api = inject(Api);
  private readonly auth = inject(Auth);
  readonly id = input.required<string>(); // from the route
  readonly claim = signal<StaffClaim | null>(null);
  readonly error = signal('');
  /** Only decides what to show. The backend applies the same rule for real. */
  readonly canAct = computed(() => {
    const s = this.auth.session();
    return s?.role === 'MANAGER' || s?.username === this.claim()?.assignedOfficer;
  });
  /** Anyone who can open this page covers its market, so only the approver is ruled out. */
  readonly canSettle = computed(() => this.auth.session()?.username !== this.claim()?.approvedBy);
  amount: number | null = null;
  text = '';

  constructor() {
    poll(() => this.api.staffClaim(this.id()), (c) => this.claim.set(c), (e) => this.error.set(errorText(e)));
  }

  act(action: string, body: object = {}) {
    this.api.staffAction(this.id(), action, body).subscribe({
      next: (c) => { this.claim.set(c); this.error.set(''); this.amount = null; this.text = ''; },
      error: (e) => this.error.set(errorText(e)),
    });
  }
}
