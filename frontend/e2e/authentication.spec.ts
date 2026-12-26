import { expect, test } from '@playwright/test';

const roles = [
  { role: 'ADMIN', link: 'Administration', forbidden: '/approvals' },
  { role: 'DEVELOPER', link: 'Soumissions', forbidden: '/administration' },
  { role: 'REVIEWER', link: 'Approbations', forbidden: '/administration' }
];

for (const { role, link, forbidden } of roles) {
  test(`Keycloak PKCE, Gateway et navigation ${role}`, async ({ page }, testInfo) => {
    const username = process.env[`RG_E2E_${role}_USERNAME`];
    const password = process.env[`RG_E2E_${role}_PASSWORD`];
    test.skip(!username || !password, 'Compte Keycloak temporaire requis dans l’environnement.');
    let pkce = false;
    page.on('request', request => {
      const url = new URL(request.url());
      if (url.pathname.endsWith('/protocol/openid-connect/auth') &&
          url.searchParams.get('client_id') === 'releaseguard-web' &&
          url.searchParams.get('code_challenge_method') === 'S256') pkce = true;
    });
    await page.goto('/login');
    await page.getByRole('button', { name: 'Se connecter avec Keycloak' }).click();
    await page.locator('#username').fill(username!);
    await page.locator('#password').fill(password!);
    const apiResponse = page.waitForResponse(response =>
      response.url().includes('/gateway/application-service/api/applications') && response.status() === 200);
    await page.locator('#kc-login').click();
    await apiResponse;
    expect(pkce).toBe(true);
    await expect(page.getByRole('heading', { name: 'Vue d’ensemble' })).toBeVisible();
    await expect(page.getByRole('link', { name: link })).toBeVisible();
    await expect(page.getByText('Connecté', { exact: true })).toBeVisible();
    if (role === 'ADMIN') await page.screenshot({ path: testInfo.outputPath('overview.png'), fullPage: true });
    await page.goto(forbidden);
    await expect(page.getByRole('heading', { name: 'Accès refusé' })).toBeVisible();
    await page.getByRole('link', { name: 'Retour à la vue d’ensemble' }).click();
    await page.getByRole('button', { name: 'Se déconnecter' }).click();
    await expect(page.getByRole('heading', { name: 'Connexion à ReleaseGuard' })).toBeVisible();
  });
}
