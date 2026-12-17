import { Routes } from '@angular/router';
import { homeRedirect, roleGuard } from './core/auth';
import { Login } from './login';

/**
 * One app, two areas. Each area is guarded by role and loaded only when needed, so a
 * claimant never downloads the staff screens. The backend still enforces every rule.
 */
export const routes: Routes = [
  { path: 'login', component: Login },
  {
    path: 'claims',
    canMatch: [roleGuard('CLAIMANT')],
    children: [
      { path: '', loadComponent: () => import('./claimant/my-claims').then((m) => m.MyClaims) },
      { path: 'new', loadComponent: () => import('./claimant/new-claim').then((m) => m.NewClaim) },
      { path: ':id', loadComponent: () => import('./claimant/my-claim').then((m) => m.MyClaim) },
    ],
  },
  {
    path: 'staff',
    canMatch: [roleGuard('OFFICER', 'MANAGER')],
    children: [
      { path: '', loadComponent: () => import('./staff/queue').then((m) => m.Queue) },
      { path: 'workload', loadComponent: () => import('./staff/workload').then((m) => m.WorkloadPage) },
      { path: 'claims/:id', loadComponent: () => import('./staff/staff-claim').then((m) => m.StaffClaimPage) },
    ],
  },
  { path: '**', canActivate: [homeRedirect], component: Login },
];
