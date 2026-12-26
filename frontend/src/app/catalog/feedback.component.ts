import { Component, input } from '@angular/core';

@Component({ selector: 'rg-feedback', template: `
  @if (error()) { <div class="catalog-alert error-text" role="alert"><i class="pi pi-exclamation-circle"></i> {{ error() }}</div> }
  @if (notice()) { <div class="catalog-alert success-text" role="status"><i class="pi pi-check-circle"></i> {{ notice() }}</div> }
` })
export class FeedbackComponent {
  readonly error = input('');
  readonly notice = input('');
}
