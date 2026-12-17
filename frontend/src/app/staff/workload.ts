import { DecimalPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { Api } from '../core/api';
import { errorText } from '../core/auth';
import { ClaimStatus, STATUS_LABEL, Workload } from '../core/models';
import { poll } from '../core/poll';

@Component({
  selector: 'app-workload',
  imports: [DecimalPipe],
  template: `
    <h1>Workload</h1>
    @if (error()) { <p class="error" role="alert">{{ error() }}</p> }
    @if (data(); as w) {
      <div class="tiles">
        @for (s of statuses; track s) {
          <div class="card tile"><b>{{ w.claimsByStatus[s] }}</b>{{ label[s] }}</div>
        }
        <div class="card tile"><b>{{ w.overdueClaims }}</b>Open over 7 days</div>
        <div class="card tile"><b>{{ w.averageHoursToDecision === null ? '–' : (w.averageHoursToDecision | number: '1.0-1') }}</b>
          Average hours to decide, last 30 days</div>
      </div>
      <div class="split even">
        <section class="card scroll">
          <h2>Outstanding exposure</h2>
          <table>
            <thead><tr><th>Market</th><th class="num">Open claims</th><th class="num">Exposure</th></tr></thead>
            <tbody>
              @for (e of w.exposure; track e.market) {
                <tr><td>{{ e.market }}</td><td class="num">{{ e.openClaims }}</td>
                  <td class="num">{{ e.currency }} {{ e.amount | number: '1.2-2' }}</td></tr>
              } @empty { <tr><td colspan="3">No open claims.</td></tr> }
            </tbody>
          </table>
          <small>Each market is in its own currency, so there is no combined total.</small>
        </section>
        <section class="card scroll">
          <h2>Team</h2>
          <table>
            <thead><tr><th>Officer</th><th class="num">Open</th><th class="num">Decided, last 30 days</th></tr></thead>
            <tbody>
              @for (o of w.officers; track o.officer) {
                <tr><td>{{ o.officer }}</td><td class="num">{{ o.openClaims }}</td><td class="num">{{ o.decidedLast30Days }}</td></tr>
              } @empty { <tr><td colspan="3">No claims assigned yet.</td></tr> }
            </tbody>
          </table>
        </section>
      </div>
    }`,
})
export class WorkloadPage {
  private readonly api = inject(Api);
  readonly statuses = Object.keys(STATUS_LABEL) as ClaimStatus[];
  readonly label = STATUS_LABEL;
  readonly data = signal<Workload | null>(null);
  readonly error = signal('');

  constructor() {
    poll(() => this.api.workload(), (w) => { this.data.set(w); this.error.set(''); }, (e) => this.error.set(errorText(e)));
  }
}
