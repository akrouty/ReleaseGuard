import { expect, Page, test, APIRequestContext } from '@playwright/test';

const sha = '0123456789abcdef0123456789abcdef01234567';
async function login(page: Page, role: string) {
  await page.goto('/login');
  await page.getByRole('button', { name: 'Se connecter avec Keycloak' }).click();
  await page.locator('#username').fill(process.env[`RG_E2E_${role}_USERNAME`]!);
  await page.locator('#password').fill(process.env[`RG_E2E_${role}_PASSWORD`]!);
  await page.locator('#kc-login').click();
  await expect(page.getByRole('heading', { name: 'Vue d’ensemble' })).toBeVisible();
}
async function token(request: APIRequestContext, role: string) {
  const response = await request.post('http://localhost:8080/realms/releaseguard/protocol/openid-connect/token', {
    form: { grant_type: 'password', client_id: 'releaseguard-cli',
      username: process.env[`RG_E2E_${role}_USERNAME`]!, password: process.env[`RG_E2E_${role}_PASSWORD`]! }
  });
  expect(response.ok()).toBeTruthy();
  return (await response.json()).access_token as string;
}
async function setup(request: APIRequestContext, suffix: string) {
  const access = await token(request, 'ADMIN');
  const headers = { Authorization: 'Bearer ' + access };
  const post = async (path: string, data: unknown) => {
    const response = await request.post('/gateway/application-service/api' + path, { headers, data });
    expect(response.ok()).toBeTruthy();
    return response.json();
  };
  const name = 'Workflow ' + suffix;
  const app = await post('/applications', { code: 'workflow-' + suffix, name, tags: [] });
  const env = await post(`/applications/${app.id}/environments`, { code: 'PROD', name: 'Production' });
  const policy = await post(`/environments/${env.id}/policies`, { manualApprovalRequired: true, maxReportAgeHours: null,
    rules: [{ metric: 'CODE_COVERAGE', operator: 'GTE', thresholdValue: 85 }] });
  await post(`/policies/${policy.id}/activate`, {});
  return { name, code: app.code as string, env };
}
function bundle(run: string, coverage: number) {
  return { pipelineProvider: 'CI', pipelineRunId: run, commitSha: sha, reports: [{
    reportType: 'CODE_QUALITY', pipelineRunId: run, commitSha: sha,
    producedAt: new Date(Date.now() - 60000).toISOString(), data: { coveragePercent: coverage }
  }] };
}
const ready = ['ADMIN', 'DEVELOPER', 'REVIEWER'].every(role =>
  process.env[`RG_E2E_${role}_USERNAME`] && process.env[`RG_E2E_${role}_PASSWORD`]);

test('Release, preuves, évaluation et décisions avec rôles distincts', async ({ page, browser, request }) => {
  test.skip(!ready, 'Comptes Keycloak de test requis.');
  test.setTimeout(180_000);
  const fixture = await setup(request, Date.now().toString());
  await login(page, 'DEVELOPER');
  await page.getByRole('link', { name: 'Releases' }).click();
  await page.getByRole('button', { name: 'Nouvelle release' }).click();
  const releaseForm = page.locator('rg-release-form');
  const app = releaseForm.locator('select');
  await expect(app.locator('option')).not.toHaveCount(1);
  for (let i = 0; i < 20 && !(await app.locator('option').allTextContents()).some(t => t.includes(fixture.name)); i++) {
    await releaseForm.getByRole('button', { name: 'Page suivante' }).click();
    await expect(releaseForm.getByText(new RegExp('Page ' + (i + 2) + ' sur'))).toBeVisible();
  }
  await app.selectOption({ label: fixture.name + ' · ' + fixture.code });
  await page.getByLabel('Version', { exact: true }).fill('v1-' + Date.now());
  await page.getByLabel('Commit SHA').fill(sha);
  await page.getByRole('button', { name: 'Créer la release' }).click();
  await expect(page.getByRole('button', { name: 'Importer des preuves' })).toBeVisible();
  await page.getByRole('button', { name: 'Importer des preuves' }).click();
  await page.getByLabel('Contenu JSON').fill('{invalid');
  await page.getByRole('button', { name: 'Importer', exact: true }).click();
  await expect(page.getByRole('alert')).toContainText('JSON');
  await page.getByLabel('Contenu JSON').fill(JSON.stringify(bundle('run-pass', 90)));
  await page.getByRole('button', { name: 'Importer', exact: true }).click();
  await expect(page.getByText('Preuves importées.')).toBeVisible();
  const releaseUrl = page.url();
  const submit = async (run = 'run-pass') => {
    await page.getByLabel('Environnement', { exact: true }).selectOption({ label: 'Production' });
    const bundles = page.getByLabel('Bundle', { exact: true });
    const label = await bundles.locator('option').filter({ hasText: run }).textContent();
    await bundles.selectOption({ label: label!.trim() });
    await page.getByRole('button', { name: 'Soumettre', exact: true }).click();
    await expect(page.getByRole('heading', { name: /Demande #/ })).toBeVisible();
  };
  await submit();
  await expect(page.getByText('AWAITING_APPROVAL', { exact: true })).toBeVisible({ timeout: 90_000 });
  const first = page.url();
  await page.getByRole('link', { name: /Voir l’évaluation/ }).click();
  await expect(page.getByRole('heading', { name: 'Règles évaluées' })).toBeVisible();
  await expect(page.getByText('PASS', { exact: true }).first()).toBeVisible();
  await page.goto(releaseUrl);
  await page.getByRole('button', { name: 'Importer des preuves' }).click();
  await page.getByLabel('Contenu JSON').fill(JSON.stringify(bundle('run-pass-2', 90)));
  await page.getByRole('button', { name: 'Importer', exact: true }).click();
  await expect(page.getByText('Preuves importées.')).toBeVisible();
  await submit('run-pass-2');
  await expect(page.getByText('AWAITING_APPROVAL', { exact: true })).toBeVisible({ timeout: 90_000 });
  const second = page.url();
  await page.goto(releaseUrl);
  await page.getByRole('button', { name: 'Importer des preuves' }).click();
  await page.getByLabel('Fichier JSON').setInputFiles({
    name: 'preuves.json', mimeType: 'application/json', buffer: Buffer.from(JSON.stringify(bundle('run-fail', 60)))
  });
  await expect(page.getByLabel('Contenu JSON')).toHaveValue(/run-fail/);
  await page.getByRole('button', { name: 'Importer', exact: true }).click();
  await expect(page.getByText('Preuves importées.')).toBeVisible();
  await submit('run-fail');
  await expect(page.getByText('BLOCKED', { exact: true })).toBeVisible({ timeout: 90_000 });
  await page.getByRole('link', { name: /Voir l’évaluation/ }).click();
  await expect(page.getByText('Recommandation', { exact: false })).toBeVisible();
  const context = await browser.newContext({ baseURL: 'http://localhost:4200' });
  const reviewer = await context.newPage();
  await login(reviewer, 'REVIEWER');
  await reviewer.goto(first);
  await reviewer.getByRole('button', { name: 'Approuver' }).click();
  await expect(reviewer.getByText('Un commentaire est requis.')).toBeVisible();
  await reviewer.getByLabel('Commentaire').fill('Revue validée');
  await reviewer.getByRole('button', { name: 'Approuver' }).click();
  await expect(reviewer.getByText('AUTHORIZED', { exact: true })).toBeVisible();
  await reviewer.goto(second);
  await reviewer.getByLabel('Commentaire').fill('Revue refusée');
  await reviewer.getByRole('button', { name: 'Refuser' }).click();
  await expect(reviewer.getByText('REJECTED', { exact: true })).toBeVisible();
  await expect(reviewer.getByRole('button', { name: 'Importer des preuves' })).toHaveCount(0);
  await context.close();
});

test('Un demandeur REVIEWER ne peut pas approuver sa propre demande', async ({ page, request }) => {
  test.skip(!ready || !process.env['RG_E2E_DUAL_USERNAME'] || !process.env['RG_E2E_DUAL_PASSWORD'], 'Compte DEVELOPER et REVIEWER requis.');
  test.setTimeout(150_000);
  const fixture = await setup(request, Date.now().toString());
  const access = await token(request, 'DUAL');
  const headers = { Authorization: 'Bearer ' + access };
  const base = '/gateway/release-service/api';
  const post = async (path: string, data: unknown) => {
    const response = await request.post(base + path, { headers, data });
    expect(response.ok()).toBeTruthy();
    return response.json();
  };
  const release = await post('/releases', { applicationId: fixture.env.applicationId, versionLabel: 'dual', commitSha: sha });
  const evidence = await post(`/releases/${release.id}/evidence-bundles`, bundle('dual-run', 90));
  const submission = await post(`/releases/${release.id}/submissions`, { environmentId: fixture.env.id, evidenceBundleId: evidence.id });
  await expect.poll(async () => {
    const response = await request.get(base + '/submissions/' + submission.id, { headers });
    return (await response.json()).workflowStatus;
  }, { timeout: 90_000 }).toBe('AWAITING_APPROVAL');
  await login(page, 'DUAL');
  await page.goto('/work/submissions/' + submission.id);
  await expect(page.getByText('Le demandeur ne peut pas revoir sa propre demande.')).toBeVisible();
  await expect(page.getByRole('button', { name: 'Approuver' })).toHaveCount(0);
  const denied = await request.post(base + `/submissions/${submission.id}/approval`, { headers,
    data: { decision: 'APPROVE', comment: 'Test de séparation' } });
  expect(denied.status()).toBe(403);
  const reviewer = await token(request, 'REVIEWER');
  const forbidden = await request.post(base + '/releases', { headers: { Authorization: 'Bearer ' + reviewer },
    data: { applicationId: fixture.env.applicationId, versionLabel: 'forbidden', commitSha: sha } });
  expect(forbidden.status()).toBe(403);
});
