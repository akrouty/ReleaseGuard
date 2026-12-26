import { APIRequestContext, expect, Page, test } from '@playwright/test';

const sha = '0123456789abcdef0123456789abcdef01234567';
const ready = ['ADMIN', 'DEVELOPER', 'REVIEWER'].every(role =>
  process.env[`RG_E2E_${role}_USERNAME`] && process.env[`RG_E2E_${role}_PASSWORD`]);
async function token(request: APIRequestContext, role: string): Promise<string> {
  const response = await request.post('http://localhost:8080/realms/releaseguard/protocol/openid-connect/token', {
    form: { grant_type: 'password', client_id: 'releaseguard-cli',
      username: process.env[`RG_E2E_${role}_USERNAME`]!, password: process.env[`RG_E2E_${role}_PASSWORD`]! }
  });
  expect(response.ok()).toBeTruthy();
  return (await response.json()).access_token;
}
async function login(page: Page, role: string) {
  await page.goto('/login');
  await page.getByRole('button', { name: 'Se connecter avec Keycloak' }).click();
  await page.locator('#username').fill(process.env[`RG_E2E_${role}_USERNAME`]!);
  await page.locator('#password').fill(process.env[`RG_E2E_${role}_PASSWORD`]!);
  await page.locator('#kc-login').click();
  await expect(page.getByRole('heading', { name: 'Vue d’ensemble' })).toBeVisible();
}
function localDate(date: Date) {
  return new Date(date.getTime() - date.getTimezoneOffset() * 60_000).toISOString().slice(0, 16);
}

test('Dashboard et comparaison historique avec les trois rôles', async ({ page, browser, request }) => {
  test.skip(!ready, 'Comptes Keycloak de test requis.');
  test.setTimeout(240_000);
  const admin = await token(request, 'ADMIN'), dev = await token(request, 'DEVELOPER');
  const headers = (access: string) => ({ Authorization: 'Bearer ' + access });
  const post = async (path: string, data: unknown, access: string) => {
    const response = await request.post('/gateway/' + path, { headers: headers(access), data });
    expect(response.ok(), path + ' HTTP ' + response.status()).toBeTruthy();
    return response.json();
  };
  const get = async (path: string) => {
    const response = await request.get('/gateway/' + path, { headers: headers(admin) });
    expect(response.ok(), path + ' HTTP ' + response.status()).toBeTruthy();
    return response.json();
  };
  const suffix = Date.now().toString(), name = 'What-if ' + suffix, code = 'what-if-' + suffix;
  const app = await post('application-service/api/applications', { code, name, tags: [] }, admin);
  const env = await post(`application-service/api/applications/${app.id}/environments`, { code: 'PROD', name: 'Production' }, admin);
  const policy = (threshold: number) => ({ manualApprovalRequired: true, maxReportAgeHours: null,
    rules: [{ metric: 'CODE_COVERAGE', operator: 'GTE', thresholdValue: threshold }] });
  const baseline = await post(`application-service/api/environments/${env.id}/policies`, policy(85), admin);
  await post(`application-service/api/policies/${baseline.id}/activate`, {}, admin);
  const candidate = await post(`application-service/api/environments/${env.id}/policies`, policy(95), admin);
  const release = await post('release-service/api/releases', { applicationId: app.id, versionLabel: 'v1', commitSha: sha }, dev);
  const submissions: number[] = [];
  for (const [index, coverage] of [75, 90, 99].entries()) {
    const run = 'run-' + index;
    const bundle = await post(`release-service/api/releases/${release.id}/evidence-bundles`, {
      pipelineProvider: 'CI', pipelineRunId: run, commitSha: sha,
      reports: [{ reportType: 'CODE_QUALITY', pipelineRunId: run, commitSha: sha,
        producedAt: new Date(Date.now() - 60_000).toISOString(), data: { coveragePercent: coverage } }]
    }, dev);
    const submission = await post(`release-service/api/releases/${release.id}/submissions`,
      { environmentId: env.id, evidenceBundleId: bundle.id }, dev);
    await expect.poll(async () => (await get(`release-service/api/submissions/${submission.id}`)).workflowStatus,
      { timeout: 90_000 }).not.toBe('PENDING');
    submissions.push(submission.id);
  }
  const before = await Promise.all(submissions.map(id => get('release-service/api/submissions/' + id)));
  const evaluations = await Promise.all(before.map(s => get('evaluation-service/api/evaluations/' + s.evaluationId)));
  const input = { applicationId: app.id, environmentId: env.id, baselinePolicyVersionId: baseline.id,
    candidatePolicyVersionId: candidate.id, periodFrom: new Date(Date.now() - 86_400_000).toISOString(),
    periodTo: new Date(Date.now() + 86_400_000).toISOString(), limit: 2 };
  const denied = await request.post('/gateway/evaluation-service/api/simulations', { headers: headers(dev), data: input });
  expect(denied.status()).toBe(403);
  await login(page, 'DEVELOPER');
  await expect(page.getByRole('img', { name: 'Répartition des verdicts récents' })).toBeVisible();
  await page.getByRole('link', { name: 'Simulations' }).click();
  await expect(page.getByRole('button', { name: 'Nouvelle simulation' })).toHaveCount(0);
  const context = await browser.newContext({ baseURL: 'http://localhost:4200' });
  const reviewer = await context.newPage();
  await login(reviewer, 'REVIEWER');
  await reviewer.getByRole('link', { name: 'Simulations' }).click();
  const fill = async (p: Page, limit: number) => {
    await p.getByRole('button', { name: 'Nouvelle simulation' }).click();
    const form = p.locator('rg-simulation-form'), apps = form.getByLabel('Application');
    await expect(apps.locator('option')).not.toHaveCount(1);
    for (let i = 0; i < 20 && !(await apps.locator('option').allTextContents()).some(t => t.includes(name)); i++) {
      await form.getByRole('button', { name: 'Page suivante' }).click();
      await expect(form.getByText(new RegExp('Page ' + (i + 2) + ' sur'))).toBeVisible();
    }
    await apps.selectOption({ label: name + ' · ' + code });
    await form.getByLabel('Environnement').selectOption({ label: 'Production' });
    await form.getByLabel('Politique de référence').selectOption({ label: 'V1 · ACTIVE' });
    await form.getByLabel('Politique candidate').selectOption({ label: 'V2 · DRAFT' });
    await form.getByLabel('Début inclus').fill(localDate(new Date(Date.now() - 86_400_000)));
    await form.getByLabel('Fin exclue').fill(localDate(new Date(Date.now() + 86_400_000)));
    await form.getByLabel('Limite d’échantillonnage').fill(String(limit));
    const response = p.waitForResponse(r => r.url().includes('/gateway/evaluation-service/api/simulations') && r.request().method() === 'POST');
    await form.getByRole('button', { name: 'Lancer la simulation' }).click();
    const result = await response;
    expect(result.status()).toBe(201);
    const run = await result.json();
    await expect(p.getByRole('heading', { name: 'Simulation #' + run.id })).toBeVisible();
    return run;
  };
  const run = await fill(reviewer, 2);
  expect(run.sampleSize).toBe(2);
  expect(run.matchingCount).toBe(3);
  expect(run.truncated).toBeTruthy();
  expect(run.passToNonPass).toBe(1);
  expect(run.statistics.baselineCounts.PASS).toBe(2);
  expect(run.statistics.candidateCounts.FAIL).toBe(1);
  await expect(reviewer.getByRole('img', { name: 'Verdicts par politique' })).toBeVisible();
  await reviewer.locator('rg-count-chart').first().getByText('Données du graphique').click();
  await expect(reviewer.locator('rg-count-chart').getByRole('columnheader', { name: 'Candidate' })).toBeVisible();
  await expect(reviewer.getByRole('img', { name: 'Transitions des verdicts' })).toBeVisible();
  await reviewer.getByText('Comparer les règles').nth(1).click();
  await expect(reviewer.getByText('Recommandation', { exact: false }).first()).toBeVisible();
  const adminContext = await browser.newContext({ baseURL: 'http://localhost:4200', viewport: { width: 390, height: 844 } });
  const adminPage = await adminContext.newPage();
  await login(adminPage, 'ADMIN');
  await adminPage.getByRole('button', { name: 'Ouvrir le menu' }).click();
  await expect(adminPage.getByRole('link', { name: 'Simulations' })).toBeVisible();
  await adminPage.keyboard.press('Escape');
  await expect(adminPage.getByRole('button', { name: 'Ouvrir le menu' })).toBeFocused();
  await adminPage.getByRole('button', { name: 'Ouvrir le menu' }).click();
  await adminPage.getByRole('link', { name: 'Simulations' }).click();
  const limited = await fill(adminPage, 1);
  expect(limited.sampleSize).toBe(1);
  expect(limited.truncated).toBeTruthy();
  expect(await Promise.all(submissions.map(id => get('release-service/api/submissions/' + id)))).toEqual(before);
  expect(await Promise.all(before.map(s => get('evaluation-service/api/evaluations/' + s.evaluationId)))).toEqual(evaluations);
  expect((await get(`application-service/api/policies/${baseline.id}`)).status).toBe('ACTIVE');
  expect((await get(`application-service/api/policies/${candidate.id}`)).status).toBe('DRAFT');
  await adminContext.close(); await context.close();
});
