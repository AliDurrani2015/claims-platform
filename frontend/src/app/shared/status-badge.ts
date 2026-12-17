import { Component, computed, input } from '@angular/core';
import { ClaimStatus, STATUS_LABEL } from '../core/models';

@Component({
  selector: 'app-status',
  template: `<span class="badge {{ status() }}">{{ label() }}</span>`,
})
export class StatusBadge {
  readonly status = input.required<ClaimStatus>();
  readonly label = computed(() => STATUS_LABEL[this.status()]);
}
