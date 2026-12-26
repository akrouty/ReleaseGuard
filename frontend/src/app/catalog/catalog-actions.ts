import { computed, DestroyRef, Directive, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize, Observable } from 'rxjs';
import { catalogError } from '../core/catalog-api.service';

@Directive()
export abstract class CatalogActions {
  private readonly destroy = inject(DestroyRef);
  private readonly pending = signal(0);
  readonly busy = computed(() => this.pending() > 0);
  readonly error = signal('');
  readonly notice = signal('');

  protected perform<T>(request: Observable<T>, success: (result: T) => void): void {
    this.error.set('');
    this.notice.set('');
    this.pending.update(n => n + 1);
    request.pipe(takeUntilDestroyed(this.destroy), finalize(() => this.pending.update(n => n - 1))).subscribe({
      next: success, error: error => this.error.set(catalogError(error))
    });
  }
}
