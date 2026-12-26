import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin, map, of, switchMap } from 'rxjs';
import { ButtonModule } from 'primeng/button';
import { AuthService } from '../core/auth.service';
import { ApplicationView, CatalogApi } from '../core/catalog-api.service';
import { Evaluation, Verdict, WorkflowApi } from '../core/workflow-api.service';
import { CatalogActions } from '../catalog/catalog-actions';
import { FeedbackComponent } from '../catalog/feedback.component';
import { CountChartComponent } from '../shared/count-chart.component';
import { verdictCounts, verdicts } from '../simulations/simulation-utils';

export function recentEvaluations(api: WorkflowApi) {
  return api.evaluations(0, 100).pipe(switchMap(first => {
    const last = Math.max(0, Math.ceil(first.totalElements / 100) - 1);
    if (!last) return of({ total: first.totalElements, items: first.content });
    const pages = last === 1 ? [1] : [last - 1, last];
    return forkJoin(pages.map(page => api.evaluations(page, 100))).pipe(map(results => ({
      total: first.totalElements, items: [...(last === 1 ? first.content : []), ...results.flatMap(p => p.content)].slice(-100)
    })));
  }));
}

@Component({ selector: 'rg-overview', imports: [RouterLink, ButtonModule, FeedbackComponent, CountChartComponent],
  templateUrl: './overview.component.html' })
export class OverviewComponent extends CatalogActions {
  private readonly catalog = inject(CatalogApi);
  private readonly workflow = inject(WorkflowApi);
  readonly auth = inject(AuthService);
  readonly applications = signal<ApplicationView[]>([]);
  readonly totals = signal<{ applications: number; releases: number; submissions: number; evaluations: number } | null>(null);
  readonly sampleSize = signal(0);
  readonly labels = verdicts;
  readonly series = signal<{ label: string; values: number[] }[]>([]);
  constructor() { super(); this.load(); }
  load(): void {
    this.perform(forkJoin({
      apps: this.catalog.applicationsPreview(), releases: this.workflow.releases(),
      submissions: this.workflow.submissions(), evaluations: recentEvaluations(this.workflow)
    }), result => {
      this.applications.set(result.apps.content);
      this.totals.set({ applications: result.apps.totalElements, releases: result.releases.totalElements,
        submissions: result.submissions.totalElements, evaluations: result.evaluations.total });
      const counts: Partial<Record<Verdict, number>> = {};
      for (const e of result.evaluations.items as Evaluation[]) counts[e.verdict] = (counts[e.verdict] ?? 0) + 1;
      this.sampleSize.set(result.evaluations.items.length);
      this.series.set([{ label: 'Évaluations', values: verdictCounts(counts) }]);
    });
  }
}
