import { Component, input, OnInit, output, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { inject } from '@angular/core';
import { ButtonModule } from 'primeng/button';
import { InputTextModule } from 'primeng/inputtext';
import { ApplicationInput, ApplicationUpdate, ApplicationView, TagView } from '../core/catalog-api.service';

@Component({ selector: 'rg-application-form', imports: [ReactiveFormsModule, ButtonModule, InputTextModule], template: `
  <form class="catalog-form" [formGroup]="form" (ngSubmit)="submit()">
    <h2>{{ application() ? 'Modifier l’application' : 'Nouvelle application' }}</h2>
    @if (!application()) {
      <label>Code <input pInputText formControlName="code" aria-label="Code" maxlength="255" required />
        @if (form.controls.code.touched && form.controls.code.invalid) { <small class="field-error">Le code est requis.</small> }
      </label>
    } @else { <p>Code immuable · {{ application()!.code }}</p> }
    <label>Nom <input pInputText formControlName="name" aria-label="Nom" maxlength="255" required />
      @if (form.controls.name.touched && form.controls.name.invalid) { <small class="field-error">Le nom est requis.</small> }
    </label>
    <label>Description <textarea formControlName="description" maxlength="255" rows="3"></textarea></label>
    <label>URL du dépôt <input pInputText formControlName="repositoryUrl" maxlength="255" placeholder="https://…" /></label>
    <fieldset><legend>Tags</legend><div class="tag-options">
      @for (tag of tags(); track tag.id) {
        <label class="check-label"><input type="checkbox" [checked]="selected().includes(tag.label)" [disabled]="selected().length >= 50 && !selected().includes(tag.label)" (change)="toggle(tag.label)" /> {{ tag.label }}</label>
      } @empty { <span class="muted">Aucun tag disponible. Créez un tag depuis le catalogue.</span> }
    </div></fieldset>
    @if (application()) { <label class="check-label"><input type="checkbox" formControlName="active" /> Application active</label> }
    <div class="inline-actions"><p-button type="submit" label="Enregistrer" ariaLabel="Enregistrer" icon="pi pi-check" [disabled]="busy()" />
      <p-button type="button" label="Annuler" ariaLabel="Annuler" severity="secondary" [outlined]="true" (onClick)="cancel.emit()" /></div>
  </form>` })
export class ApplicationFormComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  readonly application = input<ApplicationView | null>(null);
  readonly tags = input<TagView[]>([]);
  readonly busy = input(false);
  readonly save = output<ApplicationInput | ApplicationUpdate>();
  readonly cancel = output<void>();
  readonly selected = signal<string[]>([]);
  readonly form = this.fb.nonNullable.group({
    code: ['', [Validators.required, Validators.pattern(/.*\S.*/), Validators.maxLength(255)]],
    name: ['', [Validators.required, Validators.pattern(/.*\S.*/), Validators.maxLength(255)]],
    description: ['', Validators.maxLength(255)], repositoryUrl: ['', Validators.maxLength(255)], active: [true]
  });
  ngOnInit(): void {
    const app = this.application();
    if (app) {
      this.form.patchValue({ code: app.code, name: app.name, description: app.description ?? '', repositoryUrl: app.repositoryUrl ?? '', active: app.active });
      this.selected.set([...app.tags]);
    }
  }
  toggle(tag: string): void { this.selected.update(tags => tags.includes(tag) ? tags.filter(t => t !== tag) : [...tags, tag]); }
  submit(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid || this.selected().length > 50 || this.busy()) return;
    const v = this.form.getRawValue();
    const common = { name: v.name.trim(), description: v.description.trim() || null, repositoryUrl: v.repositoryUrl.trim() || null, tags: this.selected() };
    this.save.emit(this.application() ? { ...common, active: v.active } : { ...common, code: v.code.trim() });
  }
}
