import { Component, inject } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { map } from 'rxjs';

@Component({ selector: 'rg-planned-page', template: `
  <div class="page-heading"><div><div class="eyebrow">ESPACE DE TRAVAIL</div><h1>{{ title() }}</h1></div></div>
  <section class="content-panel"><div class="empty-state"><i class="pi pi-file-edit"></i>
    <strong>Page en préparation</strong><span>Cette fonctionnalité sera disponible dans une prochaine phase.</span>
  </div></section>` })
export class PlannedPageComponent {
  private readonly route = inject(ActivatedRoute);
  readonly title = toSignal(this.route.data.pipe(map(data => String(data['title']))), { initialValue: '' });
}
