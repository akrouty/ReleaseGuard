import { Component, inject } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { AuthService } from '../core/auth.service';
import { BrandComponent } from '../layout/brand.component';

@Component({ selector: 'rg-login', imports: [ButtonModule, BrandComponent], template: `
  <div class="login-layout">
    <div class="login-brand"><rg-brand /></div>
    <main class="login-card">
      <div class="eyebrow">CONSOLE DEVSECOPS</div>
      <h1>Connexion à ReleaseGuard</h1>
      <p>Accédez à votre espace de gouvernance avec votre compte Keycloak.</p>
      @if (expired) { <div class="notice" role="alert">Votre session a expiré. Connectez-vous à nouveau.</div> }
      @if (auth.connectionError()) { <div class="notice" role="alert">Keycloak est indisponible. Vérifiez son démarrage puis réessayez.</div> }
      <p-button label="Se connecter avec Keycloak" icon="pi pi-sign-in" (onClick)="auth.login()" />
      <div class="login-note"><i class="pi pi-lock" aria-hidden="true"></i> Authentification sécurisée par OpenID Connect</div>
    </main>
  </div>` })
export class LoginComponent {
  readonly auth = inject(AuthService);
  readonly expired = inject(ActivatedRoute).snapshot.queryParamMap.has('expired');
  private readonly router = inject(Router);
  constructor() { if (this.auth.authenticated() && !this.expired) void this.router.navigate(['/overview']); }
}
