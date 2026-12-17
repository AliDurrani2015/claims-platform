import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Api } from '../core/api';
import { errorText } from '../core/auth';
import { StaffFilter, StaffPage } from '../core/models';
import { poll } from '../core/poll';
import { StatusBadge } from '../shared/status-badge';

@Component({
  selector: 'app-queue',
  imports: [RouterLink, StatusBadge, DatePipe, DecimalPipe],
  template: `
    <h1>Claims</h1>
    <div class="tabs">
      @for (f of filters; track f.key) {
        <button [class.on]="filter() === f.key" (click)="show(f.key)">{{ f.label }}</button>
      }
    </div>
    @if (error()) { <p class="error" role="alert">{{ error() }}</p> }
    @if (page(); as p) {
      <div class="card scroll">
        <table>
          <thead><tr><th>Claim</th><th>Type</th><th>Submitted</th><th>Status</th><th>Officer</th>
            <th class="num">{{ filter() === 'CLOSED' ? 'Approved' : 'Exposure' }}</th><th></th></tr></thead>
          <tbody>
            @for (c of p.items; track c.id) {
              <tr>
                <td><a [routerLink]="['/staff/claims', c.id]">{{ c.reference }}</a></td>
                <td>{{ c.type === 'MOTOR' ? 'Motor' : 'Property' }}</td>
                <td>{{ c.createdAt | date: 'd MMM, HH:mm' }}</td>
                <td><app-status [status]="c.status" /></td>
                <td>{{ c.assignedOfficer ?? '–' }}</td>
                <td class="num">{{ c.currency }} {{ (filter() === 'CLOSED' ? c.approvedAmount ?? 0 : c.exposure) | number }}
                  @if (c.needsManager) { <small class="warn">Needs manager</small> }</td>
                <td>@if (c.status === 'SUBMITTED') { <button class="small" (click)="pickUp(c.id)">Pick up</button> }</td>
              </tr>
            } @empty { <tr><td colspan="7">No claims here.</td></tr> }
          </tbody>
        </table>
      </div>
      @if (p.total > p.size) {
        <div class="row">
          <button class="secondary" [disabled]="p.page === 0" (click)="go(p.page - 1)">Previous</button>
          <span>{{ p.page * p.size + 1 }}–{{ p.page * p.size + p.items.length }} of {{ p.total }}</span>
          <button class="secondary" [disabled]="(p.page + 1) * p.size >= p.total" (click)="go(p.page + 1)">Next</button>
        </div>
      }
    }`,
})
export class Queue {
  private readonly api = inject(Api);
  readonly filters: { key: StaffFilter; label: string }[] = [
    { key: 'UNASSIGNED', label: 'Waiting for pick-up' }, { key: 'MINE', label: 'My claims' },
    { key: 'OPEN', label: 'All open' }, { key: 'CLOSED', label: 'Closed' },
  ];
  readonly filter = signal<StaffFilter>('UNASSIGNED');
  readonly page = signal<StaffPage | null>(null);
  readonly error = signal('');
  private pageNo = 0;

  constructor() {
    poll(() => this.load(), (p) => this.page.set(p), (e) => this.error.set(errorText(e)));
  }

  show(filter: StaffFilter) { this.filter.set(filter); this.error.set(''); this.go(0); }

  go(page: number) {
    this.pageNo = page;
    const filter = this.filter();
    this.load().subscribe({
      // Ignore a slow answer for a tab the user has already left
      next: (p) => { if (filter === this.filter()) this.page.set(p); },
      error: (e) => this.error.set(errorText(e)),
    });
  }

  pickUp(id: string) {
    this.api.staffAction(id, 'pick-up').subscribe({
      next: () => this.show('MINE'),
      error: (e) => { this.go(this.pageNo); this.error.set(errorText(e)); },
    });
  }

  private load() { return this.api.queue(this.filter(), this.pageNo); }
}
