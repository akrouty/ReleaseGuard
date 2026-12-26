import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Page } from './catalog-api.service';

export interface ReleaseView { id: number; applicationId: number; versionLabel: string; commitSha: string; createdBy: string; createdAt: string; }
export type ReportType = 'BUILD' | 'DEPENDENCY_SCAN' | 'CODE_QUALITY' | 'SECURITY_SCAN' | 'UNIT_TESTS';
export interface Report { reportType: ReportType; pipelineRunId: string; commitSha: string; producedAt: string; data: Record<string, unknown>; artifactDigest?: string | null; }
export interface BundleInput { pipelineProvider: string; pipelineRunId: string; commitSha: string; reports: Report[]; }
export interface BundleView extends BundleInput { id: number; releaseId: number; source: string; submittedAt: string; }
export type WorkflowStatus = 'PENDING' | 'BLOCKED' | 'AWAITING_APPROVAL' | 'AUTHORIZED' | 'REJECTED' | 'EVALUATION_ERROR';
export type Verdict = 'PASS' | 'FAIL' | 'INCOMPLETE' | 'INVALID_EVIDENCE';
export interface Submission { id: number; releaseId: number; bundleId: number; environmentId: number; policyId: number; requestedBy: string; requestedAt: string; workflowStatus: WorkflowStatus; evaluationId: number | null; verdict: Verdict | null; }
export interface RuleResult { metric: string; operator: string; expected: number; observed: number | null; status: 'PASS' | 'FAIL' | 'MISSING' | 'INVALID'; reason: string; recommendation: string | null; }
export interface Evaluation { id: number; submissionId: number; releaseId: number; applicationId: number; environmentId: number; policyVersionId: number; commitSha: string; requestedAt: string; evaluatedAt: string; verdict: Verdict; results: RuleResult[]; }
export type Decision = 'APPROVE' | 'REJECT';
export interface Approval { id: number; submissionId: number; decision: Decision; reviewedBy: string; reviewedAt: string; comment: string; }

@Injectable({ providedIn: 'root' })
export class WorkflowApi {
  private readonly http = inject(HttpClient);
  private readonly release = '/gateway/release-service/api';
  private readonly evaluation = '/gateway/evaluation-service/api';
  releases(page = 0) { return this.http.get<Page<ReleaseView>>(this.release + '/releases', { params: { page, size: 10 } }); }
  releaseById(id: number) { return this.http.get<ReleaseView>(this.release + '/releases/' + id); }
  createRelease(input: Pick<ReleaseView, 'applicationId' | 'versionLabel' | 'commitSha'>) { return this.http.post<ReleaseView>(this.release + '/releases', input); }
  bundles(id: number) { return this.http.get<BundleView[]>(this.release + '/releases/' + id + '/evidence-bundles'); }
  importBundle(id: number, input: BundleInput) { return this.http.post<BundleView>(this.release + '/releases/' + id + '/evidence-bundles', input); }
  submit(id: number, environmentId: number, evidenceBundleId: number) {
    return this.http.post<Submission>(this.release + '/releases/' + id + '/submissions', { environmentId, evidenceBundleId });
  }
  submissions(page = 0) { return this.http.get<Page<Submission>>(this.release + '/submissions', { params: { page, size: 10 } }); }
  submission(id: number) { return this.http.get<Submission>(this.release + '/submissions/' + id); }
  review(id: number, decision: Decision, comment: string) {
    return this.http.post<Approval>(this.release + '/submissions/' + id + '/approval', { decision, comment });
  }
  evaluations(page = 0, size = 10) { return this.http.get<Page<Evaluation>>(this.evaluation + '/evaluations', { params: { page, size } }); }
  evaluationById(id: number) { return this.http.get<Evaluation>(this.evaluation + '/evaluations/' + id); }
}
