import { Component, input, output } from '@angular/core';
import { ButtonModule } from 'primeng/button';

@Component({ selector: 'rg-pager', imports: [ButtonModule], template: `
  <div class="catalog-pager" aria-label="Pagination">
    <span>{{ total() }} résultat(s) · Page {{ page() + 1 }} sur {{ pages() || 1 }}</span>
    <div class="inline-actions">
      <p-button icon="pi pi-chevron-left" ariaLabel="Page précédente" severity="secondary" [outlined]="true"
        [disabled]="page() === 0" (onClick)="change.emit(page() - 1)" />
      <p-button icon="pi pi-chevron-right" ariaLabel="Page suivante" severity="secondary" [outlined]="true"
        [disabled]="page() + 1 >= pages()" (onClick)="change.emit(page() + 1)" />
    </div>
  </div>` })
export class PagerComponent {
  readonly page = input.required<number>();
  readonly pages = input.required<number>();
  readonly total = input.required<number>();
  readonly change = output<number>();
}
