import { DatePipe } from '@angular/common';
import { Component, input } from '@angular/core';
import { Activity } from '../core/models';

@Component({
  selector: 'app-history',
  imports: [DatePipe],
  template: `
    <h2>History</h2>
    <ol class="history">
      @for (a of items(); track $index) {
        <li>
          <div>{{ a.message }}</div>
          <small>{{ a.actor }}, {{ a.at | date: 'd MMM y, HH:mm' }}</small>
        </li>
      }
    </ol>`,
})
export class History {
  readonly items = input.required<Activity[]>();
}
