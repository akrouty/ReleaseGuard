import { Component, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Evaluation, WorkflowApi } from '../core/workflow-api.service';
import { CatalogActions } from '../catalog/catalog-actions';
import { FeedbackComponent } from '../catalog/feedback.component';
import { metrics } from '../catalog/policy-rules';

@Component({ selector: 'rg-evaluation-detail', imports: [RouterLink, FeedbackComponent], templateUrl: './evaluation-detail.component.html' })
export class EvaluationDetailComponent extends CatalogActions {
  readonly evaluation = signal<Evaluation | null>(null);
  readonly metricLabel = (metric: string) => metrics.find(m => m.value === metric)?.label ?? metric;
  constructor() {
    super();
    const id = Number(inject(ActivatedRoute).snapshot.paramMap.get('id'));
    if (!Number.isSafeInteger(id) || id < 1) { this.error.set('Identifiant invalide.'); return; }
    this.perform(inject(WorkflowApi).evaluationById(id), e => this.evaluation.set(e));
  }
}
