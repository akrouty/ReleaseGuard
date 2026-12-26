import { Component, inject, input, OnChanges, output, SimpleChanges } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ButtonModule } from 'primeng/button';
import { InputTextModule } from 'primeng/inputtext';
import { EnvironmentView } from '../core/catalog-api.service';

export interface EnvironmentFormValue { code: string; name: string; active: boolean; }
@Component({ selector: 'rg-environment-form', imports: [ReactiveFormsModule, ButtonModule, InputTextModule], template: `
  <form class="catalog-form" [formGroup]="form" (ngSubmit)="submit()">
    <h2>{{ environment() ? 'Modifier l’environnement' : 'Nouvel environnement' }}</h2>
    @if (!environment()) {
      <label>Code <input pInputText formControlName="code" maxlength="255" required />
        @if (form.controls.code.touched && form.controls.code.invalid) { <small class="field-error">Le code est requis.</small> }
      </label>
    } @else { <p>Code immuable · {{ environment()!.code }}</p> }
    <label>Nom <input pInputText formControlName="name" maxlength="255" required />
      @if (form.controls.name.touched && form.controls.name.invalid) { <small class="field-error">Le nom est requis.</small> }
    </label>
    @if (environment()) { <label class="check-label"><input type="checkbox" formControlName="active" /> Environnement actif</label> }
    <div class="inline-actions"><p-button type="submit" label="Enregistrer" ariaLabel="Enregistrer" icon="pi pi-check" [disabled]="busy()" />
      <p-button type="button" label="Annuler" ariaLabel="Annuler" severity="secondary" [outlined]="true" (onClick)="cancel.emit()" /></div>
  </form>` })
export class EnvironmentFormComponent implements OnChanges {
  private readonly fb = inject(FormBuilder);
  readonly environment = input<EnvironmentView | null>(null);
  readonly busy = input(false);
  readonly save = output<EnvironmentFormValue>();
  readonly cancel = output<void>();
  readonly form = this.fb.nonNullable.group({
    code: ['', [Validators.required, Validators.pattern(/.*\S.*/), Validators.maxLength(255)]],
    name: ['', [Validators.required, Validators.pattern(/.*\S.*/), Validators.maxLength(255)]], active: [true]
  });
  ngOnChanges(changes: SimpleChanges): void {
    if (!changes['environment']) return;
    const env = this.environment();
    this.form.reset(env ? { code: env.code, name: env.name, active: env.active } : { code: '', name: '', active: true });
  }
  submit(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid || this.busy()) return;
    const value = this.form.getRawValue();
    this.save.emit({ code: value.code.trim(), name: value.name.trim(), active: value.active });
  }
}
