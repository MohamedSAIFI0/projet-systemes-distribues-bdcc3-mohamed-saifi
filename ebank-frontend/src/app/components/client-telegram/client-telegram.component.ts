import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { TelegramLinkStatus } from '../../models/credit.model';
import { CreditApiService } from '../../services/credit-api.service';

@Component({
  selector: 'app-client-telegram',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="page-header">
      <div class="page-eyebrow">Canal Sécurisé</div>
      <h1 class="page-title">Liaison Telegram</h1>
      <p class="page-subtitle">Associez votre compte Telegram pour consulter vos crédits et déposer des demandes via le bot E-Bank.</p>
    </div>

    <div class="tg-grid">
      <section class="bank-card">
        <div class="tg-status-row">
          <span class="tg-label">État de la liaison</span>
          @if (status()?.linked) {
            <span class="badge badge-accepted">Compte associé</span>
          } @else if (pendingCode()) {
            <span class="badge badge-accent">Code actif</span>
          } @else {
            <span class="badge badge-pending">Non associé</span>
          }
        </div>

        @if (status()?.linked) {
          <div class="bank-card-beige tg-linked-box">
            <p class="tg-linked-title">
              Compte Telegram connecté :
              <strong class="mono">{{ status()?.telegramUsername ? '@' + status()?.telegramUsername : 'Utilisateur vérifié' }}</strong>
            </p>
            <p class="tg-linked-meta">
              Associé le {{ status()?.linkedAt | date:'dd/MM/yyyy à HH:mm' }}
            </p>
            <button type="button" class="btn btn-outline-danger btn-sm" (click)="unlink()">
              Dissocier le compte
            </button>
          </div>
        } @else {
          @if (pendingCode(); as code) {
            <div class="bank-card-dark tg-code-box">
              <div class="tg-code-label">Commande à envoyer au bot Telegram</div>
              <div class="tg-code-row">
                <code class="mono tg-code-value">/link {{ code }}</code>
                <button type="button" class="btn btn-beige btn-sm" (click)="copyCommand(code)">
                  {{ copied() ? 'Copié' : 'Copier' }}
                </button>
              </div>
              <div class="tg-code-expiry">
                Valable jusqu’à {{ pendingExpiresAt() | date:'HH:mm:ss' }} (persiste après actualisation)
              </div>
            </div>
          }

          <div class="tg-actions">
            <button type="button" class="btn btn-primary" [disabled]="generating()" (click)="generateCode()">
              {{ pendingCode() ? 'Régénérer un code' : 'Générer un code de liaison' }}
            </button>
          </div>
        }
      </section>

      <aside class="bank-card-beige tg-guide">
        <h3>Comment associer votre compte ?</h3>
        <ol>
          <li>Cliquez sur <strong>Générer un code de liaison</strong>.</li>
          <li>Ouvrez votre conversation avec le bot <strong>E-Bank</strong> sur Telegram.</li>
          <li>Envoyez la commande <code class="mono">/link &lt;CODE&gt;</code> avant son expiration.</li>
        </ol>
      </aside>
    </div>
  `,
  styles: [`
    .tg-grid {
      display: grid;
      grid-template-columns: 1.2fr 0.8fr;
      gap: 1.5rem;
      align-items: start;
    }
    .tg-status-row {
      display: flex;
      align-items: center;
      justify-content: space-between;
      padding-bottom: 1rem;
      margin-bottom: 1.25rem;
      border-bottom: 1px solid var(--border-hairline);
    }
    .tg-label {
      font-weight: 700;
      font-size: 0.95rem;
    }
    .tg-code-box {
      margin-bottom: 1.25rem;
    }
    .tg-code-label {
      font-size: 0.74rem;
      text-transform: uppercase;
      letter-spacing: 0.08em;
      color: #A1A1AA;
      margin-bottom: 0.6rem;
    }
    .tg-code-row {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 0.75rem;
    }
    .tg-code-value {
      font-size: 1.3rem;
      font-weight: 600;
      color: #FFFFFF;
      letter-spacing: 0.04em;
    }
    .tg-code-expiry {
      margin-top: 0.7rem;
      font-size: 0.78rem;
      color: #A1A1AA;
    }
    .tg-linked-title {
      margin: 0 0 0.35rem;
    }
    .tg-linked-meta {
      margin: 0 0 1rem;
      font-size: 0.84rem;
      color: var(--text-secondary);
    }
    .tg-guide h3 {
      margin: 0 0 0.85rem;
      font-size: 1rem;
    }
    .tg-guide ol {
      margin: 0;
      padding-left: 1.2rem;
      color: var(--text-secondary);
      font-size: 0.88rem;
      display: flex;
      flex-direction: column;
      gap: 0.6rem;
    }
    @media (max-width: 860px) {
      .tg-grid {
        grid-template-columns: 1fr;
      }
    }
  `]
})
export class ClientTelegramComponent implements OnInit {
  private readonly creditApi = inject(CreditApiService);

  status = signal<TelegramLinkStatus | null>(null);
  pendingCode = signal<string | null>(null);
  pendingExpiresAt = signal<string | null>(null);
  generating = signal(false);
  copied = signal(false);

  ngOnInit(): void {
    this.loadStatus();
  }

  loadStatus(): void {
    this.creditApi.getTelegramLinkStatus().subscribe({
      next: (res) => {
        this.status.set(res);
        this.pendingCode.set(res.pendingCode ?? null);
        this.pendingExpiresAt.set(res.pendingCodeExpiresAt ?? null);
      }
    });
  }

  generateCode(): void {
    this.generating.set(true);
    this.copied.set(false);
    this.creditApi.generateTelegramLinkCode().subscribe({
      next: (res) => {
        this.pendingCode.set(res.code);
        this.pendingExpiresAt.set(res.expiresAt);
        this.generating.set(false);
      },
      error: () => this.generating.set(false)
    });
  }

  unlink(): void {
    this.creditApi.unlinkTelegram().subscribe({
      next: () => {
        this.pendingCode.set(null);
        this.pendingExpiresAt.set(null);
        this.loadStatus();
      }
    });
  }

  copyCommand(code: string): void {
    navigator.clipboard?.writeText(`/link ${code}`);
    this.copied.set(true);
    setTimeout(() => this.copied.set(false), 2000);
  }
}
