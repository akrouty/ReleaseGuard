import { BundleInput, ReportType } from '../core/workflow-api.service';

const fields: Record<ReportType, string[]> = {
  BUILD: ['success'], DEPENDENCY_SCAN: ['completed'], CODE_QUALITY: ['coveragePercent'],
  SECURITY_SCAN: ['criticalCount', 'highCount'], UNIT_TESTS: ['total', 'passed']
};
const object = (v: unknown): v is Record<string, unknown> => !!v && typeof v === 'object' && !Array.isArray(v);
const sha = (v: unknown): v is string => typeof v === 'string' && /^[a-fA-F0-9]{40}$/.test(v);
const text = (v: unknown): v is string => typeof v === 'string' && !!v.trim() && v.length <= 255;
const integer = (v: unknown): v is number => typeof v === 'number' && Number.isSafeInteger(v) && v >= 0;

// Validate normalized input before sending. The service remains authoritative.
export function parseBundle(json: string, commit: string, now = Date.now()): BundleInput {
  let value: unknown;
  try { value = JSON.parse(json); } catch { throw new Error('Le fichier JSON est invalide.'); }
  if (!object(value) || !text(value['pipelineProvider']) || !text(value['pipelineRunId']) ||
      !sha(value['commitSha']) || value['commitSha'] !== commit || !Array.isArray(value['reports']) ||
      !value['reports'].length || value['reports'].length > 5) throw new Error('Vérifiez le fournisseur, le run et le commit de la release.');
  const seen = new Set<string>();
  for (const report of value['reports']) {
    if (!object(report) || typeof report['reportType'] !== 'string' || !Object.hasOwn(fields, report['reportType']) ||
        seen.has(report['reportType']) || report['pipelineRunId'] !== value['pipelineRunId'] ||
        report['commitSha'] !== commit || typeof report['producedAt'] !== 'string' ||
        !Number.isFinite(Date.parse(report['producedAt'])) || Date.parse(report['producedAt']) > now ||
        (report['artifactDigest'] != null && (typeof report['artifactDigest'] !== 'string' || report['artifactDigest'].length > 255)) ||
        !object(report['data'])) throw new Error('Rapport invalide ou provenance incohérente.');
    const type = report['reportType'] as ReportType, data = report['data'];
    seen.add(type);
    if (Object.keys(data).length !== fields[type].length || !fields[type].every(key => Object.hasOwn(data, key)))
      throw new Error('Champs de rapport manquants ou inconnus.');
    if ((type === 'BUILD' && typeof data['success'] !== 'boolean') ||
        (type === 'DEPENDENCY_SCAN' && typeof data['completed'] !== 'boolean') ||
        (type === 'CODE_QUALITY' && (typeof data['coveragePercent'] !== 'number' || !Number.isFinite(data['coveragePercent']) || data['coveragePercent'] < 0 || data['coveragePercent'] > 100)) ||
        (type === 'SECURITY_SCAN' && (!integer(data['criticalCount']) || !integer(data['highCount']))) ||
        (type === 'UNIT_TESTS' && (!integer(data['total']) || !integer(data['passed']) || data['total'] === 0 || data['passed'] > data['total'])))
      throw new Error('Valeurs de rapport invalides.');
  }
  return value as unknown as BundleInput;
}
