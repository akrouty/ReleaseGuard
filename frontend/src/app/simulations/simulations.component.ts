import { Component, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { AuthService } from '../core/auth.service';
import { SimulationApi, SimulationRun } from '../core/simulation-api.service';
import { CatalogActions } from '../catalog/catalog-actions';
import { FeedbackComponent } from '../catalog/feedback.component';
import { PagerComponent } from '../catalog/pager.component';
import { SimulationFormComponent } from './simulation-form.component';

@Component({ selector: 'rg-simulations', imports: [RouterLink, ButtonModule, FeedbackComponent, PagerComponent, SimulationFormComponent],
  templateUrl: './simulations.component.html' })
export class SimulationsComponent extends CatalogActions {
  private readonly api = inject(SimulationApi);
  private readonly router = inject(Router);
  readonly auth = inject(AuthService);
  readonly runs = signal<SimulationRun[]>([]);
  readonly page = signal(0);
  readonly pages = signal(0);
  readonly total = signal(0);
  readonly creating = signal(false);
  constructor() { super(); this.load(0); }
  load(page: number): void {
    this.perform(this.api.list(page), r => {
      this.runs.set(r.content); this.page.set(page); this.pages.set(r.totalPages); this.total.set(r.totalElements);
    });
  }
  created(run: SimulationRun): void { void this.router.navigate(['/simulations', run.id]); }
}
