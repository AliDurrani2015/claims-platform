import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { Api } from '../core/api';
import { errorText } from '../core/auth';
import { MARKETS } from '../core/models';

@Component({
  selector: 'app-new-claim',
  imports: [ReactiveFormsModule],
  template: `
    <section class="card form">
      <h1>Report an incident</h1>
      <form [formGroup]="form" (ngSubmit)="submit()">
        <div class="two">
          <label>What was damaged?
            <select formControlName="type"><option value="MOTOR">Vehicle</option><option value="PROPERTY">Property</option></select>
          </label>
          <label>Where did it happen?
            <select formControlName="market">
              @for (m of markets; track m.code) { <option [value]="m.code">{{ m.name }}</option> }
            </select>
          </label>
          <label>Policy number <input formControlName="policyNumber" maxlength="40"></label>
          <label>Date of incident <input type="date" formControlName="incidentDate" [max]="today"></label>
        </div>
        <label>What happened? <textarea rows="4" formControlName="description" maxlength="2000"></textarea></label>
        <label>Estimated cost ({{ currency() }})
          <input type="number" min="0.01" step="0.01" formControlName="estimatedAmount">
        </label>
        @if (form.invalid && form.touched) { <p class="muted">Fill in every field. The cost must be above zero.</p> }
        @if (error()) { <p class="error" role="alert">{{ error() }}</p> }
        <button [disabled]="form.invalid || busy()">Submit claim</button>
      </form>
    </section>`,
})
export class NewClaim {
  private readonly api = inject(Api);
  private readonly router = inject(Router);
  readonly markets = MARKETS;
  // Local calendar date (en-CA formats as yyyy-mm-dd); toISOString() would be a day behind in APAC mornings
  readonly today = new Date().toLocaleDateString('en-CA');
  readonly error = signal('');
  readonly busy = signal(false);
  readonly form = inject(NonNullableFormBuilder).group({
    type: ['MOTOR'],
    market: ['SG'],
    policyNumber: ['', Validators.required],
    incidentDate: [this.today, Validators.required],
    description: ['', Validators.required],
    estimatedAmount: [0, [Validators.required, Validators.min(0.01)]],
  });

  currency() { return MARKETS.find((m) => m.code === this.form.controls.market.value)?.currency; }

  submit() {
    this.busy.set(true);
    this.api.submit(this.form.getRawValue()).subscribe({
      next: (c) => this.router.navigate(['/claims', c.id]),
      error: (e) => { this.error.set(errorText(e)); this.busy.set(false); },
    });
  }
}
