import { Injectable } from '@angular/core';
import Keycloak from 'keycloak-js';
import { environment } from '../../environments/environment';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly keycloak = new Keycloak({
    url: environment.keycloakUrl,
    realm: environment.keycloakRealm,
    clientId: environment.keycloakClientId
  });

  private initialized = false;

  async init(): Promise<boolean> {
    if (this.initialized) {
      return this.keycloak.authenticated ?? false;
    }
    const authenticated = await this.keycloak.init({
      onLoad: 'check-sso',
      pkceMethod: 'S256',
      checkLoginIframe: false
    });
    this.initialized = true;
    return authenticated;
  }

  isAuthenticated(): boolean {
    return this.keycloak.authenticated ?? false;
  }

  login(): void {
    void this.keycloak.login({ redirectUri: window.location.origin });
  }

  async getValidToken(): Promise<string | undefined> {
    if (!this.keycloak.authenticated) {
      return undefined;
    }
    try {
      await this.keycloak.updateToken(30);
    } catch {
      await this.keycloak.login();
    }
    return this.keycloak.token;
  }

  get roles(): string[] {
    return this.keycloak.realmAccess?.roles ?? [];
  }

  isClient(): boolean {
    return this.roles.includes('CLIENT');
  }

  isAdvisor(): boolean {
    return this.roles.includes('CONSEILLER');
  }

  get username(): string {
    return (this.keycloak.tokenParsed?.['preferred_username'] as string) ?? 'Utilisateur';
  }

  get fullName(): string {
    return (this.keycloak.tokenParsed?.['name'] as string) ?? this.username;
  }

  logout(): void {
    this.keycloak.logout({ redirectUri: window.location.origin });
  }
}
