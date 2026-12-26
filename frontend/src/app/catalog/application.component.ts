import { Component, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { forkJoin } from 'rxjs';
import { ButtonModule } from 'primeng/button';
import { AuthService } from '../core/auth.service';
import { ApplicationInput, ApplicationUpdate, ApplicationView, CatalogApi, EnvironmentView, TagView } from '../core/catalog-api.service';
import { CatalogActions } from './catalog-actions';
import { ApplicationFormComponent } from './application-form.component';
import { EnvironmentFormComponent, EnvironmentFormValue } from './environment-form.component';
import { FeedbackComponent } from './feedback.component';
import { PagerComponent } from './pager.component';

@Component({ selector: 'rg-application', imports: [RouterLink, ButtonModule, ApplicationFormComponent, EnvironmentFormComponent, FeedbackComponent, PagerComponent], templateUrl: './application.component.html' })
export class ApplicationComponent extends CatalogActions {
  private readonly api = inject(CatalogApi);
  private readonly route = inject(ActivatedRoute);
  readonly auth = inject(AuthService);
  readonly id = signal(0);
  readonly app = signal<ApplicationView | null>(null);
  readonly tags = signal<TagView[]>([]);
  readonly environments = signal<EnvironmentView[]>([]);
  readonly editApp = signal(false);
  readonly editEnv = signal<EnvironmentView | 'new' | null>(null);
  readonly page = signal(0);
  readonly size = 10;
  readonly Math = Math;
  constructor() {
    super();
    this.route.paramMap.pipe(takeUntilDestroyed()).subscribe(params => {
      this.id.set(Number(params.get('applicationId')));
      this.app.set(null); this.editApp.set(false); this.editEnv.set(null); this.page.set(0);
      this.load();
    });
  }
  load(): void {
    const id = this.id();
    if (!Number.isSafeInteger(id) || id < 1) { this.error.set('Identifiant d’application invalide.'); return; }
    this.perform(forkJoin({ app: this.api.application(id), environments: this.api.environments(id), tags: this.api.tags() }), result => {
      if (id !== this.id()) return;
      this.app.set(result.app); this.environments.set(result.environments); this.tags.set(result.tags);
      this.page.set(Math.min(this.page(), Math.max(0, Math.ceil(result.environments.length / this.size) - 1)));
    });
  }
  visibleEnvironments(): EnvironmentView[] { return this.environments().slice(this.page() * this.size, (this.page() + 1) * this.size); }
  saveApp(input: ApplicationInput | ApplicationUpdate): void {
    if (!this.auth.isAdmin() || !('active' in input) || this.busy()) return;
    this.perform(this.api.updateApplication(this.id(), input), app => {
      this.app.set(app); this.editApp.set(false); this.notice.set('Application enregistrée.');
    });
  }
  saveEnv(value: EnvironmentFormValue): void {
    const editing = this.editEnv();
    if (!this.auth.isAdmin() || !editing || this.busy()) return;
    const request = editing === 'new' ? this.api.createEnvironment(this.id(), value.code, value.name)
      : this.api.updateEnvironment(editing.id, value.name, value.active);
    this.perform(request, () => { this.editEnv.set(null); this.load(); this.notice.set('Environnement enregistré.'); });
  }
}
