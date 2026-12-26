import { Component, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { SimulationApi, SimulationItem, SimulationRun } from '../core/simulation-api.service';
import { RuleResult } from '../core/workflow-api.service';
import { CatalogActions } from '../catalog/catalog-actions';
import { FeedbackComponent } from '../catalog/feedback.component';
import { PagerComponent } from '../catalog/pager.component';
import { CountChartComponent } from '../shared/count-chart.component';
import { transitionLabel, verdictCounts, verdicts } from './simulation-utils';

@Component({ selector: 'rg-simulation-detail', imports: [RouterLink, FeedbackComponent, PagerComponent, CountChartComponent],
  templateUrl: './simulation-detail.component.html' })
export class SimulationDetailComponent extends CatalogActions {
  private readonly api = inject(SimulationApi);
  private readonly id = Number(inject(ActivatedRoute).snapshot.paramMap.get('id'));
  readonly run = signal<SimulationRun | null>(null);
  readonly items = signal<SimulationItem[]>([]);
  readonly page = signal(0);
  readonly pages = signal(0);
  readonly total = signal(0);
  readonly labels = verdicts;
  readonly transitionLabel = transitionLabel;
  readonly transitionLabels = ['PASS vers non-PASS', 'Non-PASS vers PASS', 'Autre changement', 'Inchangé'];
  readonly transitionSeries = computed(() => {
    const r = this.run();
    return r ? [{ label: 'Demandes', values: [r.passToNonPass, r.nonPassToPass,
      r.changedVerdicts - r.passToNonPass - r.nonPassToPass, r.sampleSize - r.changedVerdicts] }] : [];
  });
  readonly series = signal<{ label: string; values: number[] }[]>([]);
  readonly blocking = signal<{ metric: string; baseline: number; candidate: number }[]>([]);
  constructor() {
    super();
    if (!Number.isSafeInteger(this.id) || this.id < 1) { this.error.set('Identifiant invalide.'); return; }
    this.perform(forkJoin({ run: this.api.get(this.id), items: this.api.items(this.id) }), r => {
      this.run.set(r.run); this.setItems(0, r.items);
      const s = r.run.statistics;
      this.series.set([{ label: 'Référence', values: verdictCounts(s.baselineCounts) },
        { label: 'Candidate', values: verdictCounts(s.candidateCounts) }]);
      this.blocking.set([...new Set([...Object.keys(s.baselineBlockingRules), ...Object.keys(s.candidateBlockingRules)])]
        .sort().map(metric => ({ metric, baseline: s.baselineBlockingRules[metric] ?? 0, candidate: s.candidateBlockingRules[metric] ?? 0 })));
    });
  }
  load(page: number): void { this.perform(this.api.items(this.id, page), r => this.setItems(page, r)); }
  private setItems(page: number, r: { content: SimulationItem[]; totalPages: number; totalElements: number }): void {
    this.items.set(r.content); this.page.set(page); this.pages.set(r.totalPages); this.total.set(r.totalElements);
  }
  ruleText(r: RuleResult): string { return r.metric + ' · ' + r.status + ' · ' + r.reason; }
}
