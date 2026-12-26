import { Component } from '@angular/core';

@Component({
  selector: 'rg-brand',
  template: `
    <span class="brand-mark" aria-hidden="true">
      <svg viewBox="0 0 32 32" fill="none"><path d="M16 3.5 27 7.7v8.1c0 6.1-4.4 10.2-11 13-6.6-2.8-11-6.9-11-13V7.7L16 3.5Z" stroke="currentColor" stroke-width="2.2" stroke-linejoin="round"/><path d="m10.8 15.8 3.5 3.5 7-7.3" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"/></svg>
    </span>
    <span class="brand-name">ReleaseGuard</span>`
})
export class BrandComponent {}
