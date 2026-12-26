import { describe, expect, it } from 'vitest';
import { RuleInput } from '../core/catalog-api.service';
import { validateRules } from './policy-rules';

describe('Validation des règles de politique', () => {
  const rule: RuleInput = { metric: 'CODE_COVERAGE', operator: 'GTE', thresholdValue: 85 };
  it('accepte les seuils aux limites et les règles booléennes', () => {
    expect(validateRules([rule, { metric: 'BUILD_SUCCESS', operator: 'EQ', thresholdValue: 1 }])).toEqual([]);
    expect(validateRules([{ ...rule, thresholdValue: 100 }])).toEqual([]);
    expect(validateRules([{ ...rule, thresholdValue: 0 }])).toEqual([]);
  });
  it('refuse doublons, opérateurs et seuils incohérents', () => {
    expect(validateRules([rule, rule]).length).toBeGreaterThan(0);
    expect(validateRules([{ ...rule, thresholdValue: 101 }]).length).toBeGreaterThan(0);
    expect(validateRules([{ ...rule, operator: 'LTE' }]).length).toBeGreaterThan(0);
    expect(validateRules([{ metric: 'BUILD_SUCCESS', operator: 'EQ', thresholdValue: 0 }]).length).toBeGreaterThan(0);
    expect(validateRules([{ metric: 'HIGH_VULNERABILITIES', operator: 'LTE', thresholdValue: 1.5 }]).length).toBeGreaterThan(0);
    expect(validateRules([]).length).toBeGreaterThan(0);
  });
});
