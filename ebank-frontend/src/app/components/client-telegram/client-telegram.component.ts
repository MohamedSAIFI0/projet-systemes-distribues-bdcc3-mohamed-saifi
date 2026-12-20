import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { Check, Copy, Send, Unlink, LucideAngularModule } from 'lucide-angular';
import { TelegramLinkStatus } from '../../models/credit.model';
import { CreditApiService } from '../../services/credit-api.service';

@Component({
  selector: 'app-client-telegram',
  standalone: true,
  imports: [CommonModule, LucideAngularModule],
  template: `
    <div class="page-head">
      <div>
        <h1 class="page-title">Liaison Telegram</h1>
        <p class="page-subtitle">Connectez votre compte Telegram pour interagir avec le bot sécurisé E-Bank.</p>
      </div>
    </div>

    <div class="tg-grid">
      <section class="surface-card">
        <div class="tg-head">
          <span class="tg-title">Statut de connexion</span>
          @if (status()?.linked) {
            <span class="status-pill status-accepted"><span class="status-dot"></span>Associé</span>
          } @else if (pendingCode()) {
            <span class="status-pill status-pending"><span class="status-dot"></span>Code actif</span>
          } @else {
            <span class="status-pill status-refused"><span class="status-dot"></span>Non associé</span>
          }
        </div>

        @if (status()?.linked) {
          <div class="surface-beige linked-box">
            <div>
              <div class="linked-user mono">
                {{ status()?.telegramUsername ? '@' + status()?.telegramUsername : 'Compte vérifié' }}
              </div>
              <div class="linked-date">
                Associé le {{ status()?.linkedAt | date:'dd/MM/yyyy à HH:mm' }}
              </div>
            </div>
            <button type="button" class="btn-action btn-ghost-danger btn-compact" (click)="unlink()">
              <lucide-icon [img]="icons.Unlink" [size]="14" />
              Dissocier
            </button>
          </div>
        } @else {
          @if (pendingCode(); as code) {
            <div class="surface-obsidian code-card">
              <div class="code-label">Commande à envoyer au bot</div>
              <div class="code-row">
                <code class="mono code-val">/link {{ code }}</code>
                <button type="button" class="btn-action btn-ghost btn-compact copy-btn" (click)="copyCommand(code)">
                  <lucide-icon [img]="copied() ? icons.Check : icons.Copy" [size]="14" />
                  {{ copied() ? 'Copié' : 'Copier' }}
                </button>
              </div>
              <div class="code-exp">
                Expire à {{ pendingExpiresAt() | date:'HH:mm:ss' }}
              </div>
            </div>
          }

          <button type="button" class="btn-action btn-obsidian" [disabled]="generating()" (click)="generateCode()">
            <lucide-icon [img]="icons.Send" [size]="15" />
            {{ pendingCode() ? 'Régénérer un code' : 'Générer un code de liaison' }}
          </button>
        }
      </section>

      <aside class="surface-beige guide-card">
        <h3>Procédure</h3>
        <ol>
          <li>Générez un code temporaire ci-contre.</li>
          <li>Ouvrez le bot <strong>E-Bank</strong> dans Telegram.</li>
          <li>Envoyez <code class="mono">/link &lt;CODE&gt;</code> avant expiration.</li>
        </ol>
      </aside>
    </div>
  `,
  styles: [`
    .tg-grid {
      display: grid;
      grid-template-columns: 1.25fr 0.75fr;
      gap: 1.5rem;
      align-items: start;
    }
    .tg-head {
      display: flex;
      align-items: center;
      justify-content: space-between;
      padding-bottom: 1rem;
      margin-bottom: 1.25rem;
      border-bottom: 1px solid var(--border-hairline);
    }
    .tg-title { font-weight: 600; font-size: 0.94rem; }
    .linked-box {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 1rem;
      padding: 1rem 1.25rem;
    }
    .linked-user { font-weight: 600; font-size: 0.95rem; }
    .linked-date { font-size: 0.8rem; color: var(--text-muted); margin-top: 0.2rem; }
    .code-card { margin-bottom: 1.25rem; padding: 1.25rem 1.4rem; }
    .code-label {
      font-size: 0.7rem;
      text-transform: uppercase;
      letter-spacing: 0.09em;
      color: #71717A;
      margin-bottom: 0.55rem;
    }
    .code-row {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 0.75rem;
    }
    .code-val {
      font-size: 1.25rem;
      font-weight: 600;
      color: #FFFFFF;
    }
    .copy-btn {
      color: #FAF8F5;
      border-color: #2E2E35;
    }
    .copy-btn:hover {
      background: #1F1F24;
      color: #FFFFFF;
    }
    .code-exp {
      margin-top: 0.65rem;
      font-size: 0.76rem;
      color: #71717A;
    }
    .guide-card h3 { margin: 0 0 0.75rem; font-size: 0.95rem; }
    .guide-card ol {
      margin: 0;
      padding-left: 1.15rem;
      font-size: 0.85rem;
      color: var(--text-secondary);
      display: flex;
      flex-direction: column;
      gap: 0.55rem;
    }
    @media (max-width: 860px) {
      .tg-grid { grid-template-columns: 1fr; }
    }
  `]
})
export class ClientTelegramComponent implements OnInit {
  private readonly creditApi = inject(CreditApiService);
  readonly icons = { Check, Copy, Send, Unlink };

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
