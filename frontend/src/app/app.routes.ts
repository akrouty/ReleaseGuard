import { Routes } from '@angular/router';
import { authGuard, roleGuard } from './core/guards';
import { ShellComponent } from './layout/shell.component';
import { LoginComponent } from './pages/login.component';
import { OverviewComponent } from './pages/overview.component';
import { ForbiddenComponent } from './pages/forbidden.component';
import { CatalogComponent } from './catalog/catalog.component';
import { ApplicationComponent } from './catalog/application.component';
import { PoliciesComponent } from './catalog/policies.component';
import { WorkListComponent } from './workflow/work-list.component';
import { ReleaseDetailComponent } from './workflow/release-detail.component';
import { SubmissionDetailComponent } from './workflow/submission-detail.component';
import { EvaluationDetailComponent } from './workflow/evaluation-detail.component';
import { SimulationsComponent } from './simulations/simulations.component';
import { SimulationDetailComponent } from './simulations/simulation-detail.component';

export const routes: Routes = [
  { path: 'login', component: LoginComponent },
  { path: 'forbidden', component: ForbiddenComponent },
  { path: '', component: ShellComponent, canActivate: [authGuard, roleGuard], children: [
    { path: 'overview', component: OverviewComponent },
    { path: 'catalog', component: CatalogComponent },
    { path: 'catalog/:applicationId', component: ApplicationComponent },
    { path: 'catalog/:applicationId/environments/:environmentId', component: PoliciesComponent },
    { path: 'releases', component: WorkListComponent, data: { mode: 'releases' } },
    { path: 'releases/:id', component: ReleaseDetailComponent },
    { path: 'evaluations', component: WorkListComponent, data: { mode: 'evaluations' } },
    { path: 'evaluations/:id', component: EvaluationDetailComponent },
    { path: 'work/submissions', component: WorkListComponent, data: { mode: 'submissions' } },
    { path: 'work/submissions/:id', component: SubmissionDetailComponent },
    { path: 'simulations', component: SimulationsComponent },
    { path: 'simulations/:id', component: SimulationDetailComponent },
    { path: 'administration', component: CatalogComponent, canActivate: [roleGuard], data: { roles: ['ADMIN'] } },
    { path: 'submissions', component: WorkListComponent, canActivate: [roleGuard], data: { mode: 'submissions', roles: ['DEVELOPER'] } },
    { path: 'approvals', component: WorkListComponent, canActivate: [roleGuard], data: { mode: 'approvals', roles: ['REVIEWER'] } },
    { path: '', pathMatch: 'full', redirectTo: 'overview' }
  ] },
  { path: '**', redirectTo: 'overview' }
];
