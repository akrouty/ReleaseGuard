import { Verdict } from '../core/workflow-api.service';
export const verdicts: Verdict[] = ['PASS', 'FAIL', 'INCOMPLETE', 'INVALID_EVIDENCE'];
export function verdictCounts(counts: Partial<Record<Verdict, number>>): number[] {
  return verdicts.map(v => counts[v] ?? 0);
}
export function simulationPeriod(from: string, to: string, limit: number) {
  const start = new Date(from), end = new Date(to);
  if (!from || !to || !Number.isFinite(start.getTime()) || !Number.isFinite(end.getTime()) ||
      start >= end || !Number.isInteger(limit) || limit < 1 || limit > 500) return null;
  return { periodFrom: start.toISOString(), periodTo: end.toISOString(), limit };
}
export const transitionLabel: Record<string, string> = {
  PASS_TO_NON_PASS: 'PASS vers non-PASS', NON_PASS_TO_PASS: 'Non-PASS vers PASS',
  UNCHANGED: 'Inchangé', VERDICT_CHANGED: 'Autre changement'
};
