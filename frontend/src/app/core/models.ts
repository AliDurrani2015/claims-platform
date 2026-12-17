/** Mirrors the backend's response types (see /v3/api-docs). */
export type Role = 'CLAIMANT' | 'OFFICER' | 'MANAGER';
export type ClaimStatus =
  | 'SUBMITTED' | 'UNDER_REVIEW' | 'INFORMATION_REQUESTED' | 'APPROVED' | 'REJECTED' | 'SETTLED';

export const STATUS_LABEL: Record<ClaimStatus, string> = {
  SUBMITTED: 'Submitted',
  UNDER_REVIEW: 'Under review',
  INFORMATION_REQUESTED: 'Information requested',
  APPROVED: 'Approved',
  REJECTED: 'Rejected',
  SETTLED: 'Settled',
};

export const MARKETS = [
  { code: 'SG', name: 'Singapore', currency: 'SGD' },
  { code: 'MY', name: 'Malaysia', currency: 'MYR' },
  { code: 'TH', name: 'Thailand', currency: 'THB' },
  { code: 'ID', name: 'Indonesia', currency: 'IDR' },
  { code: 'VN', name: 'Vietnam', currency: 'VND' },
  { code: 'PH', name: 'Philippines', currency: 'PHP' },
];

export interface Session { token: string; username: string; role: Role; market: string | null; }

export interface Activity { at: string; actor: string; type: string; message: string; }

export interface Claim {
  id: string;
  reference: string;
  type: 'MOTOR' | 'PROPERTY';
  market: string;
  currency: string;
  policyNumber: string;
  incidentDate: string;
  description: string;
  estimatedAmount: number;
  approvedAmount: number | null;
  status: ClaimStatus;
  openQuestion: string | null;
  rejectionReason: string | null;
  createdAt: string;
  updatedAt: string;
  history: Activity[];
}

export interface StaffClaim extends Claim {
  claimant: string;
  reserveAmount: number | null;
  exposure: number;
  officerAuthority: number;
  needsManager: boolean;
  assignedOfficer: string | null;
  approvedBy: string | null;
}

export interface StaffPage { items: StaffClaim[]; total: number; page: number; size: number; }
export type StaffFilter = 'UNASSIGNED' | 'MINE' | 'OPEN' | 'CLOSED';

export interface NewClaimRequest {
  type: string; market: string; policyNumber: string;
  incidentDate: string; description: string; estimatedAmount: number;
}

export interface Workload {
  claimsByStatus: Record<ClaimStatus, number>;
  overdueClaims: number;
  averageHoursToDecision: number | null;
  exposure: { market: string; currency: string; openClaims: number; amount: number }[];
  officers: { officer: string; openClaims: number; decidedLast30Days: number }[];
}

export interface Notification { id: number; claimId: string; message: string; createdAt: string; }
