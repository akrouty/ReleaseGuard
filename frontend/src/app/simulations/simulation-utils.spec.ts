import { describe, expect, it } from 'vitest';
import { simulationPeriod, verdictCounts, transitionLabel } from './simulation-utils';

describe('Comparaison What-if', () => {
  it('convertit la période valide en UTC et conserve la limite', () => {
    expect(simulationPeriod('2026-01-01T10:00:00+01:00', '2026-01-02T10:00:00+01:00', 500)).toEqual({
      periodFrom: '2026-01-01T09:00:00.000Z', periodTo: '2026-01-02T09:00:00.000Z', limit: 500
    });
  });
  it('refuse une période vide ou inversée et une limite invalide', () => {
    expect(simulationPeriod('', '', 1)).toBeNull();
    expect(simulationPeriod('2026-02-01', '2026-01-01', 1)).toBeNull();
    expect(simulationPeriod('2026-01-01', '2026-02-01', 501)).toBeNull();
    expect(simulationPeriod('2026-01-01', '2026-02-01', 1.5)).toBeNull();
  });
  it('garde les catégories absentes à zéro et distingue les transitions', () => {
    expect(verdictCounts({ PASS: 3, FAIL: 1 })).toEqual([3, 1, 0, 0]);
    expect(transitionLabel['PASS_TO_NON_PASS']).toBe('PASS vers non-PASS');
    expect(transitionLabel['NON_PASS_TO_PASS']).toBe('Non-PASS vers PASS');
  });
});
