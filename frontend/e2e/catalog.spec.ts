import { expect, Page, test } from '@playwright/test';

async function login(page: Page, role: string) {
  await page.goto('/login');
  await page.getByRole('button', { name: 'Se connecter avec Keycloak' }).click();
  await page.locator('#username').fill(process.env[`RG_E2E_${role}_USERNAME`]!);
  await page.locator('#password').fill(process.env[`RG_E2E_${role}_PASSWORD`]!);
  await page.locator('#kc-login').click();
  await expect(page.getByRole('heading', { name: 'Vue d’ensemble' })).toBeVisible();
}

test('Catalogue ADMIN et lecture des versions par les autres rôles', async ({ page, browser }) => {
  test.skip(!['ADMIN', 'DEVELOPER', 'REVIEWER'].every(role =>
    process.env[`RG_E2E_${role}_USERNAME`] && process.env[`RG_E2E_${role}_PASSWORD`]), 'Comptes Keycloak temporaires requis.');
  const suffix = Date.now().toString();
  const tag = 'f2-tag-' + suffix, code = 'f2-app-' + suffix, name = 'Application F2 ' + suffix;
  await login(page, 'ADMIN');
  await page.getByRole('link', { name: 'Catalogue' }).click();
  await expect(page.getByRole('heading', { name: 'Catalogue' })).toBeVisible();
  await page.getByRole('button', { name: 'Page suivante' }).click();
  await expect(page.getByText(/Page 2 sur/)).toBeVisible();
  await page.getByRole('button', { name: 'Page précédente' }).click();
  await expect(page.getByText(/Page 1 sur/)).toBeVisible();
  await page.getByLabel('Nouveau tag').fill(tag);
  await page.getByRole('button', { name: 'Créer le tag' }).click();
  await expect(page.getByText('Tag ' + tag + ' créé.')).toBeVisible();
  await page.getByLabel('Nouveau tag').fill(tag);
  await page.getByRole('button', { name: 'Créer le tag' }).click();
  await expect(page.getByRole('alert')).toContainText('Conflit de données');
  await page.getByRole('button', { name: 'Nouvelle application' }).click();
  await page.getByRole('button', { name: 'Enregistrer', exact: true }).click();
  await expect(page.getByText('Le code est requis.')).toBeVisible();
  await page.getByLabel('Code', { exact: true }).fill(code);
  await page.getByLabel('Nom', { exact: true }).fill(name);
  await page.getByLabel(tag, { exact: true }).check();
  await page.getByRole('button', { name: 'Enregistrer', exact: true }).click();
  await expect(page.getByText('Application ' + name + ' créée.')).toBeVisible();
  await page.getByRole('link', { name }).click();
  const appUrl = page.url();
  await page.getByRole('button', { name: 'Modifier', exact: true }).click();
  await page.getByLabel('Description').fill('Description mise à jour');
  await page.getByRole('button', { name: 'Enregistrer', exact: true }).click();
  await expect(page.getByText('Application enregistrée.')).toBeVisible();
  await page.getByRole('button', { name: 'Nouvel environnement' }).click();
  await page.getByLabel('Code', { exact: true }).fill('PROD');
  await page.getByLabel('Nom', { exact: true }).fill('Production F2');
  await page.getByRole('button', { name: 'Enregistrer', exact: true }).click();
  await expect(page.getByRole('link', { name: 'Production F2' })).toBeVisible();
  await page.getByRole('row').filter({ hasText: 'Production F2' }).getByRole('button', { name: 'Modifier' }).click();
  await page.getByLabel('Nom', { exact: true }).fill('Production validée');
  await page.getByRole('button', { name: 'Enregistrer', exact: true }).click();
  await page.getByRole('link', { name: 'Production validée' }).click();
  await expect(page.getByRole('heading', { name: 'Production validée' })).toBeVisible();
  const policyUrl = page.url();
  await page.getByRole('button', { name: 'Nouvelle version' }).click();
  await page.getByLabel('Seuil', { exact: true }).fill('101');
  await page.getByRole('button', { name: 'Enregistrer le brouillon' }).click();
  await expect(page.getByRole('alert')).toContainText('Vérifiez les seuils');
  await page.getByLabel('Seuil', { exact: true }).fill('85');
  await page.getByLabel('Approbation manuelle requise').check();
  await page.getByRole('button', { name: 'Enregistrer le brouillon' }).click();
  await expect(page.getByText('Brouillon enregistré.')).toBeVisible();
  await page.getByRole('button', { name: 'Modifier', exact: true }).click();
  await page.getByLabel('Seuil', { exact: true }).fill('90');
  await page.getByRole('button', { name: 'Enregistrer le brouillon' }).click();
  await page.getByRole('button', { name: 'Activer', exact: true }).click();
  await page.getByRole('button', { name: 'Confirmer l’activation' }).click();
  await expect(page.getByText('Politique activée.')).toBeVisible();
  await expect(page.getByText('ACTIVE', { exact: true })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Modifier', exact: true })).toHaveCount(0);
  await page.getByRole('button', { name: 'Nouvelle version' }).click();
  await page.getByRole('button', { name: 'Enregistrer le brouillon' }).click();
  await page.getByRole('button', { name: 'Activer', exact: true }).click();
  await page.getByRole('button', { name: 'Confirmer l’activation' }).click();
  await expect(page.getByText('ARCHIVED', { exact: true })).toBeVisible();
  for (const role of ['DEVELOPER', 'REVIEWER']) {
    const context = await browser.newContext({ baseURL: 'http://localhost:4200' });
    const reader = await context.newPage();
    await login(reader, role);
    await reader.goto(appUrl);
    await expect(reader.getByRole('heading', { name })).toBeVisible();
    await expect(reader.getByRole('button', { name: 'Nouvel environnement' })).toHaveCount(0);
    await reader.goto(policyUrl);
    await expect(reader.getByText('ARCHIVED', { exact: true })).toBeVisible();
    await expect(reader.getByRole('button', { name: 'Nouvelle version' })).toHaveCount(0);
    await context.close();
  }
});
