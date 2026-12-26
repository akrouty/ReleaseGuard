import { Component, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { AuthService } from '../core/auth.service';
import { Evaluation, ReleaseView, Submission, WorkflowApi } from '../core/workflow-api.service';
import { CatalogActions } from '../catalog/catalog-actions';
import { FeedbackComponent } from '../catalog/feedback.component';
import { PagerComponent } from '../catalog/pager.component';
import { ReleaseFormComponent } from './release-form.component';

type Mode = 'releases' | 'evaluations' | 'submissions' | 'approvals';
@Component({ selector: 'rg-work-list', imports: [RouterLink, ButtonModule, FeedbackComponent, PagerComponent, ReleaseFormComponent],
  templateUrl: './work-list.component.html' })
export class WorkListComponent extends CatalogActions {
  private readonly api = inject(WorkflowApi);
  private readonly router = inject(Router);
  readonly auth = inject(AuthService);
  readonly mode = inject(ActivatedRoute).snapshot.data['mode'] as Mode;
  readonly releaseFilter = Number(inject(ActivatedRoute).snapshot.queryParamMap.get('releaseId')) || null;
  readonly titles: Record<Mode, string> = { releases: 'Releases', evaluations: 'Évaluations', submissions: 'Soumissions', approvals: 'Approbations' };
  readonly releases = signal<ReleaseView[]>([]);
  readonly evaluations = signal<Evaluation[]>([]);
  readonly submissions = signal<Submission[]>([]);
  readonly page = signal(0);
  readonly pages = signal(0);
  readonly total = signal(0);
  readonly creating = signal(false);
  constructor() { super(); this.load(0); }
  load(page: number): void {
    if (this.mode === 'releases') {
      this.perform(this.api.releases(page), r => { this.releases.set(r.content); this.pagination(page, r.totalPages, r.totalElements); });
    } else if (this.mode === 'evaluations') {
      this.perform(this.api.evaluations(page), r => { this.evaluations.set(r.content); this.pagination(page, r.totalPages, r.totalElements); });
    } else {
      this.perform(this.api.submissions(page), r => {
        this.submissions.set(r.content.filter(s =>
          (this.mode !== 'approvals' || s.workflowStatus === 'AWAITING_APPROVAL') &&
          (!this.releaseFilter || s.releaseId === this.releaseFilter)));
        this.pagination(page, r.totalPages, r.totalElements);
      });
    }
  }
  private pagination(page: number, pages: number, total: number): void {
    this.page.set(page); this.pages.set(pages); this.total.set(total);
  }
  created(release: ReleaseView): void { void this.router.navigate(['/releases', release.id]); }
}
