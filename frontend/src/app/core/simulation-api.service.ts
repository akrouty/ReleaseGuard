import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Page, RuleInput } from './catalog-api.service';
import { RuleResult, Verdict } from './workflow-api.service';

export interface PolicySnapshot {
  id: number; environmentId: number; version: number; status: 'ACTIVE' | 'DRAFT' | 'ARCHIVED';
  manualApprovalRequired: boolean; maxReportAgeHours: number | null; rules: RuleInput[];
}
export interface SimulationInput {
  applicationId: number; environmentId: number; baselinePolicyVersionId: number; candidatePolicyVersionId: number;
  periodFrom: string; periodTo: string; limit: number;
}
export interface SimulationRun {
  id: number; applicationId: number; environmentId: number; baseline: PolicySnapshot; candidate: PolicySnapshot;
  periodFrom: string; periodTo: string; createdAt: string; requestedBy: string; sampleLimit: number;
  matchingCount: number; sampleSize: number; truncated: boolean; passToNonPass: number; nonPassToPass: number;
  changedVerdicts: number; distinctReleases: number; impactedReleases: number;
  statistics: { baselineCounts: Partial<Record<Verdict, number>>; candidateCounts: Partial<Record<Verdict, number>>;
    baselineBlockingRules: Record<string, number>; candidateBlockingRules: Record<string, number> };
}
export interface SimulationItem {
  id: number; historicalEvaluationId: number; submissionId: number; releaseId: number; requestedAt: string;
  historicalVerdict: Verdict; baselineVerdict: Verdict; candidateVerdict: Verdict; transition: string;
  baselineResults: RuleResult[]; candidateResults: RuleResult[];
}
@Injectable({ providedIn: 'root' })
export class SimulationApi {
  private readonly http = inject(HttpClient);
  private readonly base = '/gateway/evaluation-service/api/simulations';
  list(page = 0) { return this.http.get<Page<SimulationRun>>(this.base, { params: { page, size: 10 } }); }
  get(id: number) { return this.http.get<SimulationRun>(this.base + '/' + id); }
  items(id: number, page = 0) { return this.http.get<Page<SimulationItem>>(this.base + '/' + id + '/items', { params: { page, size: 10 } }); }
  create(input: SimulationInput) { return this.http.post<SimulationRun>(this.base, input); }
}
