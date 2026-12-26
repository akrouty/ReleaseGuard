import { Metric, RuleInput, RuleOperator } from '../core/catalog-api.service';

export const metrics: { value: Metric; label: string; operator: RuleOperator; boolean?: boolean; percent?: boolean }[] = [
  { value: 'TEST_PASS_RATE', label: 'Tests réussis (%)', operator: 'GTE', percent: true },
  { value: 'CODE_COVERAGE', label: 'Couverture (%)', operator: 'GTE', percent: true },
  { value: 'CRITICAL_VULNERABILITIES', label: 'Vulnérabilités critiques', operator: 'LTE' },
  { value: 'HIGH_VULNERABILITIES', label: 'Vulnérabilités élevées', operator: 'LTE' },
  { value: 'BUILD_SUCCESS', label: 'Build réussi', operator: 'EQ', boolean: true },
  { value: 'DEPENDENCY_SCAN_PRESENT', label: 'Rapport de dépendances présent', operator: 'EQ', boolean: true }
];
export function metricInfo(metric: Metric) { return metrics.find(item => item.value === metric)!; }

export function validateRules(rules: RuleInput[]): string[] {
  const errors: string[] = [];
  if (!rules.length || rules.length > 6) errors.push('Ajoutez entre une et six règles.');
  if (new Set(rules.map(rule => rule.metric)).size !== rules.length) errors.push('Chaque métrique doit être unique.');
  for (const rule of rules) {
    const info = metrics.find(item => item.value === rule.metric);
    const value = rule.thresholdValue;
    if (!info || rule.operator !== info.operator || !Number.isFinite(value) || value < 0 || value > 99999999 ||
        Math.abs(value * 10000 - Math.round(value * 10000)) > 0.000001 ||
        (info.boolean && value !== 1) || (info.percent && value > 100) ||
        (!info.boolean && !info.percent && !Number.isInteger(value))) {
      errors.push('Vérifiez les seuils des règles et leurs unités.'); break;
    }
  }
  return errors;
}
