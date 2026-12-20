import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { Router } from '@angular/router';
import { ArrowRight, ShieldCheck, LucideAngularModule } from 'lucide-angular';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, LucideAngularModule],
  template: `
    <div class="login-shell">
      <!-- Left: Obsidian Editorial Panel -->
      <section class="login-left">
        <div class="login-brand">
          <div class="brand-mark">E</div>
          <div>
            <div class="brand-name">E-Bank</div>
            <div class="brand-sub">Crédit Privé</div>
          </div>
        </div>

        <div class="login-hero">
          <div class="hero-accent"></div>
          <h1>Financement privé, simple et transparent.</h1>
          <p>
            Simulez votre crédit, déposez votre dossier en ligne et suivez chaque étape de décision en temps réel.
          </p>
        </div>

        <div class="login-foot">
          <span>E-Bank · Services Financiers</span>
        </div>
      </section>

      <!-- Right: Warm Off-White Sign-In Panel -->
      <section class="login-right">
        <div class="surface-card login-card">
          <div class="login-eyebrow">Accès Client &amp; Conseiller</div>
          <h2>Connexion à votre espace</h2>
          <p class="login-desc">
            Authentifiez-vous via votre identifiant bancaire pour accéder à vos dossiers et outils de financement.
          </p>

          <button type="button" class="btn-action btn-obsidian btn-login" (click)="auth.login()">
            <span>Se connecter</span>
            <lucide-icon [img]="icons.ArrowRight" [size]="16" />
          </button>

          <div class="login-note">
            <lucide-icon [img]="icons.ShieldCheck" [size]="15" />
            <span>Authentification chiffrée OAuth 2.0 / OIDC</span>
          </div>
        </div>
      </section>
    </div>
  `,
  styles: [`
    .login-shell {
      min-height: 100vh;
      display: grid;
      grid-template-columns: 1.05fr 0.95fr;
    }
    .login-left {
      background: var(--bg-obsidian);
      color: var(--text-inverse);
      padding: 2.5rem 3.25rem;
      display: flex;
      flex-direction: column;
      justify-content: space-between;
      border-right: 1px solid var(--bg-obsidian-border);
    }
    .login-brand {
      display: flex;
      align-items: center;
      gap: 0.8rem;
    }
    .brand-mark {
      width: 34px;
      height: 34px;
      border-radius: 9px;
      background: var(--accent-gradient);
      color: #FFFFFF;
      display: grid;
      place-items: center;
      font-weight: 700;
      font-size: 1rem;
    }
    .brand-name { font-weight: 700; font-size: 1.05rem; letter-spacing: -0.02em; }
    .brand-sub { font-size: 0.68rem; color: #71717A; text-transform: uppercase; letter-spacing: 0.08em; }
    .login-hero {
      max-width: 460px;
    }
    .hero-accent {
      width: 44px;
      height: 3px;
      border-radius: 999px;
      background: var(--accent-gradient);
      margin-bottom: 1.5rem;
    }
    .login-hero h1 {
      margin: 0 0 1rem;
      font-size: 2.35rem;
      font-weight: 600;
      line-height: 1.15;
      letter-spacing: -0.03em;
    }
    .login-hero p {
      margin: 0;
      font-size: 0.98rem;
      color: #A1A1AA;
      line-height: 1.6;
    }
    .login-foot {
      font-size: 0.76rem;
      color: #52525B;
    }
    .login-right {
      background: var(--bg-canvas);
      display: grid;
      place-items: center;
      padding: 2rem;
    }
    .login-card {
      width: min(420px, 100%);
      padding: 2.25rem;
    }
    .login-eyebrow {
      font-size: 0.7rem;
      font-weight: 700;
      text-transform: uppercase;
      letter-spacing: 0.09em;
      color: var(--accent-cherry);
      margin-bottom: 0.5rem;
    }
    .login-card h2 {
      margin: 0 0 0.5rem;
      font-size: 1.45rem;
      font-weight: 600;
      letter-spacing: -0.02em;
    }
    .login-desc {
      margin: 0 0 1.75rem;
      font-size: 0.88rem;
      color: var(--text-secondary);
      line-height: 1.55;
    }
    .btn-login {
      width: 100%;
      height: 44px;
      font-size: 0.9rem;
    }
    .login-note {
      margin-top: 1.25rem;
      padding-top: 1rem;
      border-top: 1px solid var(--border-hairline);
      display: flex;
      align-items: center;
      gap: 0.5rem;
      font-size: 0.76rem;
      color: var(--text-muted);
    }
    @media (max-width: 860px) {
      .login-shell { grid-template-columns: 1fr; }
      .login-left { padding: 2rem; gap: 2rem; }
    }
  `]
})
export class LoginComponent implements OnInit {
  readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  readonly icons = { ArrowRight, ShieldCheck };

  ngOnInit(): void {
    if (this.auth.isAuthenticated()) {
      void this.router.navigateByUrl(
        this.auth.isAdvisor() ? '/conseiller/tableau-de-bord' : '/client/simulateur'
      );
    }
  }
}
