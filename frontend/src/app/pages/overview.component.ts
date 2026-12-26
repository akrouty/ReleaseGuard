import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ButtonModule } from 'primeng/button';
import { AuthService } from '../core/auth.service';
import { ApplicationView, CatalogApi } from '../core/catalog-api.service';

@Component({ selector: 'rg-overview', imports: [ButtonModule], templateUrl: './overview.component.html' })
export class OverviewComponent {
  private readonly api = inject(CatalogApi);
  private readonly destroy = inject(DestroyRef);
  readonly auth = inject(AuthService);
  readonly loading = signal(false);
  readonly error = signal(false);
  readonly applications = signal<ApplicationView[]>([]);
  readonly total = signal<number | null>(null);

  constructor() { this.load(); }
  load(): void {
    this.loading.set(true);
    this.error.set(false);
    this.api.applicationsPreview().pipe(takeUntilDestroyed(this.destroy)).subscribe({
      next: page => { this.applications.set(page.content); this.total.set(page.totalElements); this.loading.set(false); },
      error: () => { this.error.set(true); this.loading.set(false); }
    });
  }
}
