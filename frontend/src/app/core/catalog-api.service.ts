import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';

export interface ApplicationView {
  id: number; code: string; name: string; description: string | null; repositoryUrl: string | null;
  active: boolean; createdAt: string; tags: string[];
}
export interface ApplicationInput { code: string; name: string; description: string | null; repositoryUrl: string | null; tags: string[]; }
export interface ApplicationUpdate extends Omit<ApplicationInput, 'code'> { active: boolean; }
export interface EnvironmentView { id: number; applicationId: number; code: string; name: string; active: boolean; }
export interface TagView { id: number; label: string; }
export type Metric = 'TEST_PASS_RATE' | 'CODE_COVERAGE' | 'CRITICAL_VULNERABILITIES' | 'HIGH_VULNERABILITIES' | 'BUILD_SUCCESS' | 'DEPENDENCY_SCAN_PRESENT';
export type RuleOperator = 'GTE' | 'LTE' | 'EQ';
export interface RuleInput { metric: Metric; operator: RuleOperator; thresholdValue: number; }
export interface PolicyInput { manualApprovalRequired: boolean; maxReportAgeHours: number | null; rules: RuleInput[]; }
export interface PolicyView extends PolicyInput {
  id: number; environmentId: number; version: number; status: 'DRAFT' | 'ACTIVE' | 'ARCHIVED';
  createdBy: string; createdAt: string; activatedAt: string | null;
}
export interface Page<T> { content: T[]; totalElements: number; totalPages: number; }

const base = '/gateway/application-service/api';
@Injectable({ providedIn: 'root' })
export class CatalogApi {
  private readonly http = inject(HttpClient);
  applications(page = 0, size = 10) { return this.http.get<Page<ApplicationView>>(`${base}/applications`, { params: { page, size } }); }
  applicationsPreview() { return this.applications(0, 5); }
  application(id: number) { return this.http.get<ApplicationView>(`${base}/applications/${id}`); }
  createApplication(input: ApplicationInput) { return this.http.post<ApplicationView>(`${base}/applications`, input); }
  updateApplication(id: number, input: ApplicationUpdate) { return this.http.put<ApplicationView>(`${base}/applications/${id}`, input); }
  tags() { return this.http.get<TagView[]>(`${base}/tags`); }
  createTag(label: string) { return this.http.post<TagView>(`${base}/tags`, { label }); }
  environments(id: number) { return this.http.get<EnvironmentView[]>(`${base}/applications/${id}/environments`); }
  createEnvironment(id: number, code: string, name: string) { return this.http.post<EnvironmentView>(`${base}/applications/${id}/environments`, { code, name }); }
  updateEnvironment(id: number, name: string, active: boolean) { return this.http.put<EnvironmentView>(`${base}/environments/${id}`, { name, active }); }
  policies(id: number) { return this.http.get<PolicyView[]>(`${base}/environments/${id}/policies`); }
  createPolicy(id: number, input: PolicyInput) { return this.http.post<PolicyView>(`${base}/environments/${id}/policies`, input); }
  updateDraft(id: number, input: PolicyInput) { return this.http.put<PolicyView>(`${base}/policies/${id}/draft`, input); }
  activate(id: number) { return this.http.post<PolicyView>(`${base}/policies/${id}/activate`, {}); }
}

export function catalogError(error: unknown): string {
  if (!(error instanceof HttpErrorResponse)) return 'Une erreur inattendue est survenue.';
  const body = error.error as { message?: string; details?: string[] } | null;
  if (error.status === 0 || error.status >= 500) return 'Le service est indisponible. Réessayez dans un instant.';
  if (error.status === 409) return 'Conflit de données ou de version. Actualisez puis réessayez.';
  if (error.status === 404) return 'La ressource demandée est introuvable.';
  if (error.status === 401 || error.status === 403) return 'Votre session ne permet pas cette opération.';
  return [body?.message || 'Les données ont été refusées.', ...(Array.isArray(body?.details) ? body.details : [])].join(' ');
}
