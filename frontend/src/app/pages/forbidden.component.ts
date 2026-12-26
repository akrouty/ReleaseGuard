import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({ selector: 'rg-forbidden', imports: [RouterLink], template: `
  <div class="login-layout"><main class="login-card">
    <div class="eyebrow">ERREUR 403</div><h1>Accès refusé</h1>
    <p>Votre compte ne dispose pas du rôle nécessaire pour accéder à cette ressource.</p>
    <a class="primary-link" routerLink="/overview">Retour à la vue d’ensemble</a>
  </main></div>` })
export class ForbiddenComponent {}
