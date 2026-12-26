import { describe, expect, it } from 'vitest';
import { parseBundle } from './evidence';

const sha = '0123456789abcdef0123456789abcdef01234567';
const now = Date.parse('2026-01-02T00:00:00Z');
const bundle = () => ({
  pipelineProvider: 'CI', pipelineRunId: 'run-1', commitSha: sha,
  reports: [{ reportType: 'CODE_QUALITY', pipelineRunId: 'run-1', commitSha: sha,
    producedAt: '2026-01-01T00:00:00Z', data: { coveragePercent: 85 } }]
});
describe('Import des preuves', () => {
  it('accepte un rapport normalisé cohérent', () => {
    expect(parseBundle(JSON.stringify(bundle()), sha, now).reports[0].data['coveragePercent']).toBe(85);
  });
  it('refuse les commits, runs, dates et types incohérents', () => {
    const b = bundle();
    expect(() => parseBundle(JSON.stringify(b), 'f'.repeat(40), now)).toThrow();
    b.reports[0].pipelineRunId = 'other';
    expect(() => parseBundle(JSON.stringify(b), sha, now)).toThrow();
    b.reports[0].pipelineRunId = 'run-1';
    b.reports[0].producedAt = '2027-01-01T00:00:00Z';
    expect(() => parseBundle(JSON.stringify(b), sha, now)).toThrow();
  });
  it('refuse les doublons et les seuils hors plage', () => {
    const b = bundle();
    b.reports.push({ ...b.reports[0] });
    expect(() => parseBundle(JSON.stringify(b), sha, now)).toThrow();
    b.reports.pop();
    b.reports[0].data.coveragePercent = 101;
    expect(() => parseBundle(JSON.stringify(b), sha, now)).toThrow();
  });
});
