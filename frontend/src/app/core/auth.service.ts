import { Injectable, computed, signal } from '@angular/core';
import Keycloak from 'keycloak-js';

export type Role = 'ADMIN' | 'DEVELOPER' | 'REVIEWER';
const allowedRoles: readonly Role[] = ['ADMIN', 'DEVELOPER', 'REVIEWER'];

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly oidc = new Keycloak({ url: 'http://localhost:8080', realm: 'releaseguard', clientId: 'releaseguard-web' });
  private readonly session = signal(false);
  private readonly roleState = signal<Role[]>([]);
  private readonly nameState = signal('');
  private readonly subjectState = signal('');
  readonly authenticated = this.session.asReadonly();
  readonly roles = this.roleState.asReadonly();
  readonly displayName = this.nameState.asReadonly();
  readonly subject = this.subjectState.asReadonly();
  readonly connectionError = signal(false);
  readonly initials = computed(() => this.displayName().slice(0, 2).toUpperCase());

  async initialize(): Promise<void> {
    this.oidc.onAuthSuccess = () => this.sync();
    this.oidc.onAuthRefreshSuccess = () => this.sync();
    this.oidc.onAuthLogout = () => this.clear();
    this.oidc.onAuthRefreshError = () => this.clear();
    this.oidc.onTokenExpired = () => { void this.refresh(); };
    try {
      await this.oidc.init({ onLoad: 'check-sso', flow: 'standard', pkceMethod: 'S256', checkLoginIframe: false });
      this.sync();
    } catch {
      this.connectionError.set(true);
      this.clear();
    }
  }

  private sync(): void {
    const roles = this.oidc.realmAccess?.roles ?? [];
    this.session.set(!!this.oidc.authenticated);
    this.roleState.set(allowedRoles.filter(role => roles.includes(role)));
    this.nameState.set(String(this.oidc.tokenParsed?.['preferred_username'] ?? this.oidc.tokenParsed?.['sub'] ?? 'Utilisateur'));
    this.subjectState.set(String(this.oidc.tokenParsed?.['sub'] ?? ''));
  }

  private clear(): void {
    this.session.set(false);
    this.roleState.set([]);
    this.nameState.set('');
    this.subjectState.set('');
  }

  endLocalSession(): void {
    this.oidc.clearToken();
    this.clear();
  }

  hasAnyRole(roles: readonly Role[]): boolean { return roles.some(role => this.roles().includes(role)); }
  isAdmin(): boolean { return this.hasAnyRole(['ADMIN']); }

  async login(): Promise<void> {
    try {
      this.connectionError.set(false);
      await this.oidc.login({ redirectUri: `${location.origin}/overview` });
    } catch { this.connectionError.set(true); }
  }

  async logout(): Promise<void> {
    try { await this.oidc.logout({ redirectUri: `${location.origin}/login` }); }
    catch { this.clear(); this.oidc.clearToken(); location.assign('/login'); }
  }

  async refresh(): Promise<string | undefined> {
    if (!this.session()) return undefined;
    try {
      await this.oidc.updateToken(30);
      this.sync();
      return this.oidc.token;
    } catch {
      this.oidc.clearToken();
      this.clear();
      return undefined;
    }
  }
}
