import { Component, inject, output, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ButtonModule } from 'primeng/button';
import { AuthService } from '../core/auth.service';
import { ApplicationView, CatalogApi, EnvironmentView, PolicyView } from '../core/catalog-api.service';
import { SimulationApi, SimulationRun } from '../core/simulation-api.service';
import { CatalogActions } from '../catalog/catalog-actions';
import { FeedbackComponent } from '../catalog/feedback.component';
import { PagerComponent } from '../catalog/pager.component';
import { simulationPeriod } from './simulation-utils';

@Component({ selector: 'rg-simulation-form', imports: [ReactiveFormsModule, ButtonModule, FeedbackComponent, PagerComponent],
  templateUrl: './simulation-form.component.html' })
export class SimulationFormComponent extends CatalogActions {
  private readonly fb = inject(FormBuilder);
  private readonly catalog = inject(CatalogApi);
  private readonly api = inject(SimulationApi);
  readonly auth = inject(AuthService);
  readonly created = output<SimulationRun>();
  readonly cancel = output<void>();
  readonly apps = signal<ApplicationView[]>([]);
  readonly envs = signal<EnvironmentView[]>([]);
  readonly policies = signal<PolicyView[]>([]);
  readonly page = signal(0);
  readonly pages = signal(0);
  readonly total = signal(0);
  readonly form = this.fb.nonNullable.group({
    applicationId: [0, Validators.min(1)], environmentId: [0, Validators.min(1)],
    baselineId: [0, Validators.min(1)], candidateId: [0, Validators.min(1)],
    from: ['', Validators.required], to: ['', Validators.required],
    limit: [100, [Validators.required, Validators.min(1), Validators.max(500)]]
  });
  constructor() {
    super();
    this.form.controls.applicationId.valueChanges.pipe(takeUntilDestroyed()).subscribe(id => this.loadEnvs(id));
    this.form.controls.environmentId.valueChanges.pipe(takeUntilDestroyed()).subscribe(id => this.loadPolicies(id));
    this.loadApps(0);
  }
  loadApps(page: number): void {
    this.form.controls.applicationId.setValue(0);
    this.perform(this.catalog.applications(page), r => {
      this.apps.set(r.content); this.page.set(page); this.pages.set(r.totalPages); this.total.set(r.totalElements);
    });
  }
  private loadEnvs(id: number): void {
    this.envs.set([]); this.policies.set([]);
    this.form.controls.environmentId.setValue(0);
    if (id > 0) this.perform(this.catalog.environments(id), envs => {
      if (this.form.controls.applicationId.value === id) this.envs.set(envs);
    });
  }
  private loadPolicies(id: number): void {
    this.policies.set([]);
    this.form.controls.baselineId.setValue(0); this.form.controls.candidateId.setValue(0);
    if (id > 0) this.perform(this.catalog.policies(id), policies => {
      if (this.form.controls.environmentId.value === id) this.policies.set(policies.filter(p => p.environmentId === id));
    });
  }
  submit(): void {
    this.form.markAllAsTouched();
    if (!this.auth.hasAnyRole(['ADMIN', 'REVIEWER']) || this.form.invalid || this.busy()) return;
    const v = this.form.getRawValue(), period = simulationPeriod(v.from, v.to, v.limit);
    if (!period || !this.envs().some(e => e.id === v.environmentId && e.applicationId === v.applicationId) ||
        ![v.baselineId, v.candidateId].every(id => this.policies().some(p => p.id === id))) {
      this.error.set('Vérifiez le périmètre, les politiques, la période et la limite.'); return;
    }
    this.perform(this.api.create({ applicationId: v.applicationId, environmentId: v.environmentId,
      baselinePolicyVersionId: v.baselineId, candidatePolicyVersionId: v.candidateId, ...period }), r => this.created.emit(r));
  }
}
