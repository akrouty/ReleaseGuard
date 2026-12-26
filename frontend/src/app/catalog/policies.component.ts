import { Component, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { forkJoin, map, switchMap, throwError } from 'rxjs';
import { ButtonModule } from 'primeng/button';
import { AuthService } from '../core/auth.service';
import { ApplicationView, CatalogApi, EnvironmentView, PolicyInput, PolicyView } from '../core/catalog-api.service';
import { CatalogActions } from './catalog-actions';
import { FeedbackComponent } from './feedback.component';
import { PagerComponent } from './pager.component';
import { PolicyFormComponent } from './policy-form.component';
import { metricInfo } from './policy-rules';

@Component({ selector: 'rg-policies', imports: [RouterLink, ButtonModule, FeedbackComponent, PagerComponent, PolicyFormComponent], templateUrl: './policies.component.html' })
export class PoliciesComponent extends CatalogActions {
  private readonly api = inject(CatalogApi);
  private readonly route = inject(ActivatedRoute);
  readonly auth = inject(AuthService);
  readonly appId = signal(0);
  readonly envId = signal(0);
  readonly app = signal<ApplicationView | null>(null);
  readonly env = signal<EnvironmentView | null>(null);
  readonly policies = signal<PolicyView[]>([]);
  readonly editing = signal<PolicyView | 'new' | null>(null);
  readonly activating = signal<PolicyView | null>(null);
  readonly page = signal(0);
  readonly size = 10;
  readonly Math = Math;
  readonly metricInfo = metricInfo;
  constructor() {
    super();
    this.route.paramMap.pipe(takeUntilDestroyed()).subscribe(params => {
      this.appId.set(Number(params.get('applicationId')));
      this.envId.set(Number(params.get('environmentId')));
      this.app.set(null); this.env.set(null); this.editing.set(null); this.activating.set(null); this.page.set(0);
      this.load();
    });
  }
  load(): void {
    const appId = this.appId(), envId = this.envId();
    if (![appId, envId].every(id => Number.isSafeInteger(id) && id > 0)) {
      this.error.set('Identifiant invalide.'); return;
    }
    const request = forkJoin({ app: this.api.application(appId), environments: this.api.environments(appId) }).pipe(
      switchMap(({ app, environments }) => {
        const env = environments.find(item => item.id === envId && item.applicationId === appId);
        return env ? this.api.policies(envId).pipe(map(policies => ({ app, env, policies })))
          : throwError(() => new HttpErrorResponse({ status: 404 }));
      })
    );
    this.perform(request, result => {
      if (appId !== this.appId() || envId !== this.envId()) return;
      this.app.set(result.app); this.env.set(result.env); this.policies.set(result.policies);
      this.page.set(Math.min(this.page(), Math.max(0, Math.ceil(result.policies.length / this.size) - 1)));
    });
  }
  visiblePolicies(): PolicyView[] { return this.policies().slice(this.page() * this.size, (this.page() + 1) * this.size); }
  save(input: PolicyInput): void {
    const editing = this.editing();
    if (!this.auth.isAdmin() || !editing || this.busy() || (editing !== 'new' && editing.status !== 'DRAFT')) return;
    const request = editing === 'new' ? this.api.createPolicy(this.envId(), input) : this.api.updateDraft(editing.id, input);
    this.perform(request, () => {
      this.editing.set(null); this.page.set(0); this.load(); this.notice.set('Brouillon enregistré.');
    });
  }
  activate(): void {
    const policy = this.activating();
    if (!this.auth.isAdmin() || !policy || policy.status !== 'DRAFT' || this.busy()) return;
    this.perform(this.api.activate(policy.id), () => {
      this.activating.set(null); this.load(); this.notice.set('Politique activée.');
    });
  }
}
