import { Component, inject, input, output, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ButtonModule } from 'primeng/button';
import { ApplicationView, CatalogApi } from '../core/catalog-api.service';
import { WorkflowApi, ReleaseView } from '../core/workflow-api.service';
import { CatalogActions } from '../catalog/catalog-actions';
import { PagerComponent } from '../catalog/pager.component';
import { FeedbackComponent } from '../catalog/feedback.component';

@Component({ selector: 'rg-release-form', imports: [ReactiveFormsModule, ButtonModule, PagerComponent, FeedbackComponent], template: `
  <form class="catalog-form" [formGroup]="form" (ngSubmit)="submit()">
    <h2>Nouvelle release</h2>
    <rg-feedback [error]="error()" />
    <label>Application
      <select formControlName="applicationId"><option [ngValue]="0">Sélectionner une application active</option>
        @for (app of apps(); track app.id) { @if (app.active) { <option [ngValue]="app.id">{{ app.name }} · {{ app.code }}</option> } }
      </select>
    </label>
    <rg-pager [page]="page()" [pages]="pages()" [total]="total()" (change)="load($event)" />
    <label>Version <input formControlName="versionLabel" maxlength="255" /></label>
    <label>Commit SHA <input formControlName="commitSha" maxlength="40" /></label>
    @if (form.touched && form.invalid) { <small class="field-error">Sélectionnez une application, une version et un SHA hexadécimal de 40 caractères.</small> }
    <div class="inline-actions"><p-button type="submit" label="Créer la release" ariaLabel="Créer la release" [disabled]="busy()" />
      <p-button type="button" label="Annuler" ariaLabel="Annuler" severity="secondary" [outlined]="true" (onClick)="cancel.emit()" /></div>
  </form>` })
export class ReleaseFormComponent extends CatalogActions {
  private readonly fb = inject(FormBuilder);
  private readonly catalog = inject(CatalogApi);
  private readonly api = inject(WorkflowApi);
  readonly created = output<ReleaseView>();
  readonly cancel = output<void>();
  readonly apps = signal<ApplicationView[]>([]);
  readonly page = signal(0);
  readonly pages = signal(0);
  readonly total = signal(0);
  readonly form = this.fb.nonNullable.group({
    applicationId: [0, Validators.min(1)], versionLabel: ['', [Validators.required, Validators.pattern(/.*\S.*/), Validators.maxLength(255)]],
    commitSha: ['', [Validators.required, Validators.pattern(/^[a-fA-F0-9]{40}$/)]]
  });
  constructor() { super(); this.load(0); }
  load(page: number): void {
    this.form.controls.applicationId.setValue(0);
    this.perform(this.catalog.applications(page), result => {
      this.apps.set(result.content); this.page.set(page); this.pages.set(result.totalPages); this.total.set(result.totalElements);
    });
  }
  submit(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid || this.busy()) return;
    const value = this.form.getRawValue();
    this.perform(this.api.createRelease({ ...value, versionLabel: value.versionLabel.trim() }), r => this.created.emit(r));
  }
}
