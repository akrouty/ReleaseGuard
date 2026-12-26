import { Component, inject, signal } from '@angular/core';
import { JsonPipe } from '@angular/common';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { forkJoin, map, switchMap } from 'rxjs';
import { ButtonModule } from 'primeng/button';
import { AuthService } from '../core/auth.service';
import { CatalogApi, EnvironmentView } from '../core/catalog-api.service';
import { BundleView, ReleaseView, WorkflowApi } from '../core/workflow-api.service';
import { CatalogActions } from '../catalog/catalog-actions';
import { FeedbackComponent } from '../catalog/feedback.component';
import { parseBundle } from './evidence';

@Component({ selector: 'rg-release-detail', imports: [RouterLink, ReactiveFormsModule, ButtonModule, FeedbackComponent, JsonPipe],
  templateUrl: './release-detail.component.html' })
export class ReleaseDetailComponent extends CatalogActions {
  private readonly api = inject(WorkflowApi);
  private readonly catalog = inject(CatalogApi);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);
  readonly auth = inject(AuthService);
  readonly release = signal<ReleaseView | null>(null);
  readonly bundles = signal<BundleView[]>([]);
  readonly environments = signal<EnvironmentView[]>([]);
  readonly importing = signal(false);
  readonly importForm = this.fb.nonNullable.group({ json: ['', Validators.required] });
  readonly submitForm = this.fb.nonNullable.group({ environmentId: [0, Validators.min(1)], bundleId: [0, Validators.min(1)] });
  constructor() {
    super();
    inject(ActivatedRoute).paramMap.pipe(takeUntilDestroyed()).subscribe(params => {
      const id = Number(params.get('id'));
      this.release.set(null); this.bundles.set([]); this.environments.set([]); this.importing.set(false);
      if (!Number.isSafeInteger(id) || id < 1) { this.error.set('Identifiant invalide.'); return; }
      this.perform(this.api.releaseById(id).pipe(switchMap(release =>
        forkJoin({ bundles: this.api.bundles(id), environments: this.catalog.environments(release.applicationId) })
          .pipe(map(data => ({ release, ...data })))
      )), data => {
        this.release.set(data.release); this.bundles.set(data.bundles); this.environments.set(data.environments);
      });
    });
  }
  async readFile(event: Event): Promise<void> {
    const file = (event.target as HTMLInputElement).files?.[0];
    if (!file) return;
    if (file.size > 1_000_000) { this.error.set('Le fichier dépasse 1 Mo.'); return; }
    try { this.importForm.controls.json.setValue(await file.text()); this.error.set(''); }
    catch { this.error.set('Impossible de lire le fichier.'); }
  }
  importEvidence(): void {
    const release = this.release();
    this.importForm.markAllAsTouched();
    if (!release || !this.auth.hasAnyRole(['DEVELOPER']) || this.importForm.invalid || this.busy()) return;
    try {
      const json = this.importForm.controls.json.value;
      if (json.length > 1_000_000) throw new Error('Le contenu dépasse 1 Mo.');
      const input = parseBundle(json, release.commitSha);
      this.perform(this.api.importBundle(release.id, input), bundle => {
        this.bundles.update(items => [...items, bundle]); this.submitForm.controls.bundleId.setValue(bundle.id);
        this.importForm.reset(); this.importing.set(false); this.notice.set('Preuves importées.');
      });
    } catch (error) { this.error.set(error instanceof Error ? error.message : 'Import invalide.'); }
  }
  submit(): void {
    const release = this.release();
    this.submitForm.markAllAsTouched();
    if (!release || !this.auth.hasAnyRole(['DEVELOPER']) || this.submitForm.invalid || this.busy()) return;
    const v = this.submitForm.getRawValue();
    if (!this.environments().some(e => e.id === v.environmentId && e.active) || !this.bundles().some(b => b.id === v.bundleId)) return;
    this.perform(this.api.submit(release.id, v.environmentId, v.bundleId), s => {
      void this.router.navigate(['/work/submissions', s.id]);
    });
  }
}
