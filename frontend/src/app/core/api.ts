import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Claim, NewClaimRequest, Notification, StaffClaim, StaffFilter, StaffPage, Workload } from './models';

@Injectable({ providedIn: 'root' })
export class Api {
  private readonly http = inject(HttpClient);

  myClaims() { return this.http.get<Claim[]>('/api/claims'); }
  myClaim(id: string) { return this.http.get<Claim>(`/api/claims/${id}`); }
  submit(claim: NewClaimRequest) { return this.http.post<Claim>('/api/claims', claim); }
  answer(id: string, answer: string) { return this.http.post<Claim>(`/api/claims/${id}/information`, { answer }); }

  queue(filter: StaffFilter, page: number) {
    return this.http.get<StaffPage>('/api/staff/claims', { params: { filter, page, size: 20 } });
  }
  staffClaim(id: string) { return this.http.get<StaffClaim>(`/api/staff/claims/${id}`); }
  staffAction(id: string, action: string, body: object = {}) {
    return this.http.post<StaffClaim>(`/api/staff/claims/${id}/${action}`, body);
  }
  workload() { return this.http.get<Workload>('/api/staff/workload'); }
  notifications() { return this.http.get<Notification[]>('/api/notifications'); }
}
