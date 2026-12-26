import { Component, inject, input, OnChanges, output, signal, SimpleChanges } from '@angular/core';
import { FormArray, FormBuilder, FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { ButtonModule } from 'primeng/button';
import { Metric, PolicyInput, PolicyView, RuleInput } from '../core/catalog-api.service';
import { metricInfo, metrics, validateRules } from './policy-rules';

function makeRule(rule?: RuleInput) {
  return new FormControl<Metric>(rule?.metric ?? 'CODE_COVERAGE', { nonNullable: true });
}
@Component({ selector: 'rg-policy-form', imports: [ReactiveFormsModule, ButtonModule], templateUrl: './policy-form.component.html' })
export class PolicyFormComponent implements OnChanges {
  private readonly fb = inject(FormBuilder);
  readonly policy = input<PolicyView | null>(null);
  readonly busy = input(false);
  readonly save = output<PolicyInput>();
  readonly cancel = output<void>();
  readonly metrics = metrics;
  readonly metricInfo = metricInfo;
  readonly errors = signal<string[]>([]);
  readonly form = this.fb.group({
    manualApprovalRequired: this.fb.nonNullable.control(false),
    maxReportAgeHours: this.fb.control<number | null>(null, [Validators.min(1), Validators.max(2147483647), Validators.pattern(/^\d+$/)]),
    rules: new FormArray([this.ruleGroup()])
  });
  get rules() { return this.form.controls.rules; }
  private ruleGroup(rule?: RuleInput) {
    return this.fb.group({
      metric: makeRule(rule),
      thresholdValue: this.fb.nonNullable.control(rule?.thresholdValue ?? 0, Validators.required)
    });
  }
  ngOnChanges(changes: SimpleChanges): void {
    if (!changes['policy']) return;
    const policy = this.policy();
    this.form.reset({ manualApprovalRequired: policy?.manualApprovalRequired ?? false, maxReportAgeHours: policy?.maxReportAgeHours ?? null });
    this.rules.clear();
    for (const rule of policy?.rules?.length ? policy.rules : [undefined]) this.rules.push(this.ruleGroup(rule));
    this.errors.set([]);
  }
  add(): void {
    if (this.rules.length >= 6) return;
    const unused = metrics.find(m => !this.rules.controls.some(r => r.controls.metric.value === m.value));
    if (unused) this.rules.push(this.ruleGroup({ metric: unused.value, operator: unused.operator, thresholdValue: unused.boolean ? 1 : 0 }));
  }
  remove(index: number): void { if (this.rules.length > 1) this.rules.removeAt(index); }
  changeMetric(index: number): void {
    const rule = this.rules.at(index);
    rule.controls.thresholdValue.setValue(metricInfo(rule.controls.metric.value).boolean ? 1 : 0);
  }
  submit(): void {
    this.form.markAllAsTouched();
    const value = this.form.getRawValue();
    const rules = value.rules.map(rule => ({ ...rule, operator: metricInfo(rule.metric).operator }));
    const errors = validateRules(rules);
    if (this.form.controls.maxReportAgeHours.invalid) errors.push('L’âge maximal doit être un nombre entier positif.');
    this.errors.set(errors);
    if (this.form.invalid || errors.length || this.busy()) return;
    this.save.emit({ ...value, rules });
  }
}
