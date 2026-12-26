import { Routes } from '@angular/router';
import { authGuard, roleGuard } from './core/guards';
import { ShellComponent } from './layout/shell.component';
import { LoginComponent } from './pages/login.component';
import { OverviewComponent } from './pages/overview.component';
import { PlannedPageComponent } from './pages/planned-page.component';
import { ForbiddenComponent } from './pages/forbidden.component';

export const routes: Routes = [
  { path: 'login', component: LoginComponent },
  { path: 'forbidden', component: ForbiddenComponent },
  { path: '', component: ShellComponent, canActivate: [authGuard, roleGuard], children: [
    { path: 'overview', component: OverviewComponent },
    { path: 'catalog', component: PlannedPageComponent, data: { title: 'Catalogue' } },
    { path: 'releases', component: PlannedPageComponent, data: { title: 'Releases' } },
    { path: 'evaluations', component: PlannedPageComponent, data: { title: 'Évaluations' } },
    { path: 'simulations', component: PlannedPageComponent, data: { title: 'Simulations' } },
    { path: 'administration', component: PlannedPageComponent, canActivate: [roleGuard], data: { title: 'Administration', roles: ['ADMIN'] } },
    { path: 'submissions', component: PlannedPageComponent, canActivate: [roleGuard], data: { title: 'Soumissions', roles: ['DEVELOPER'] } },
    { path: 'approvals', component: PlannedPageComponent, canActivate: [roleGuard], data: { title: 'Approbations', roles: ['REVIEWER'] } },
    { path: '', pathMatch: 'full', redirectTo: 'overview' }
  ] },
  { path: '**', redirectTo: 'overview' }
];
