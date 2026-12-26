import { Component, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { EMPTY, expand, switchMap, timer } from 'rxjs';
import { ButtonModule } from 'primeng/button';
import { AuthService } from '../core/auth.service';
import { Decision, Submission, WorkflowApi } from '../core/workflow-api.service';
import { CatalogActions } from '../catalog/catalog-actions';
import { FeedbackComponent } from '../catalog/feedback.component';

@Component({ selector: 'rg-submission-detail', imports: [RouterLink, ReactiveFormsModule, ButtonModule, FeedbackComponent], templateUrl: './submission-detail.component.html' })
export class SubmissionDetailComponent extends CatalogActions {
  private readonly api = inject(WorkflowApi);
  private readonly route = inject(ActivatedRoute);
  private readonly fb = inject(FormBuilder);
  readonly auth = inject(AuthService);
  readonly submission = signal<Submission | null>(null);
  readonly form = this.fb.nonNullable.group({ comment: ['', [Validators.required, Validators.pattern(/.*\S.*/), Validators.maxLength(1000)]] });
  constructor() { super(); this.load(); }
  load(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    if (!Number.isSafeInteger(id) || id < 1) { this.error.set('Identifiant invalide.'); return; }
    // Stop polling as soon as the durable state changes, and on component destruction.
    this.perform(this.api.submission(id).pipe(expand(s => s.workflowStatus === 'PENDING'
      ? timer(4000).pipe(switchMap(() => this.api.submission(id))) : EMPTY)), s => this.submission.set(s));
  }
  canReview(s: Submission): boolean {
    return this.auth.hasAnyRole(['REVIEWER']) && !!this.auth.subject() && !!s.requestedBy &&
      s.requestedBy !== 'UNAUTHENTICATED' && this.auth.subject() !== s.requestedBy &&
      s.workflowStatus === 'AWAITING_APPROVAL' && s.verdict === 'PASS';
  }
  review(decision: Decision): void {
    const s = this.submission();
    this.form.markAllAsTouched();
    if (!s || !this.canReview(s) || this.form.invalid || this.busy()) return;
    this.perform(this.api.review(s.id, decision, this.form.controls.comment.value.trim()), () => {
      this.form.reset(); this.load(); this.notice.set('Décision enregistrée.');
    });
  }
}
