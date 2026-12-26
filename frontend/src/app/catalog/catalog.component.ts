import { Component, inject, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { InputTextModule } from 'primeng/inputtext';
import { forkJoin } from 'rxjs';
import { AuthService } from '../core/auth.service';
import { ApplicationInput, ApplicationUpdate, CatalogApi, Page, ApplicationView, TagView } from '../core/catalog-api.service';
import { CatalogActions } from './catalog-actions';
import { ApplicationFormComponent } from './application-form.component';
import { FeedbackComponent } from './feedback.component';
import { PagerComponent } from './pager.component';

@Component({ selector: 'rg-catalog', imports: [RouterLink, ReactiveFormsModule, ButtonModule, InputTextModule, ApplicationFormComponent, FeedbackComponent, PagerComponent], templateUrl: './catalog.component.html' })
export class CatalogComponent extends CatalogActions {
  private readonly api = inject(CatalogApi);
  readonly auth = inject(AuthService);
  readonly page = signal(0);
  readonly data = signal<Page<ApplicationView>>({ content: [], totalElements: 0, totalPages: 0 });
  readonly tags = signal<TagView[]>([]);
  readonly editing = signal(false);
  readonly tagForm = new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.pattern(/.*\S.*/), Validators.maxLength(255)] });

  constructor() { super(); this.load(0); }
  load(page: number): void {
    this.perform(forkJoin({ page: this.api.applications(page), tags: this.api.tags() }), result => {
      this.page.set(page); this.data.set(result.page); this.tags.set(result.tags);
    });
  }
  create(input: ApplicationInput | ApplicationUpdate): void {
    if (!this.auth.isAdmin() || !('code' in input) || this.busy()) return;
    this.perform(this.api.createApplication(input), app => {
      this.editing.set(false); this.load(Math.floor(this.data().totalElements / 10)); this.notice.set(`Application ${app.name} créée.`);
    });
  }
  createTag(): void {
    this.tagForm.markAsTouched();
    if (!this.auth.isAdmin() || this.tagForm.invalid || this.busy()) return;
    this.perform(this.api.createTag(this.tagForm.value.trim()), tag => {
      this.tags.update(tags => [...tags, tag].sort((a, b) => a.label.localeCompare(b.label)));
      this.tagForm.reset(); this.notice.set(`Tag ${tag.label} créé.`);
    });
  }
}
