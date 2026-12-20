import { CommonModule } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { CreditApiService } from '../../services/credit-api.service';

@Component({
  selector: 'app-client-simulateur',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  template: `
    <div class="page-header">
      <div class="page-eyebrow">Financement Personnel</div>
      <h1 class="page-title">Simulateur &amp; Demande de Crédit</h1>
      <p class="page-subtitle">Estimez vos mensualités en temps réel avant de déposer votre dossier.</p>
    </div>

    <div class="sim-layout">
      <!-- Left: Controls & Submission -->
      <section class="bank-card">
        <h2 class="section-heading">Paramètres du prêt</h2>

        <div class="preset-row">
          @for (preset of ratePresets; track preset.label) {
            <button
              type="button"
              class="preset-pill"
              [class.active]="tauxAnnuel() === preset.rate"
              (click)="tauxAnnuel.set(preset.rate)">
              <span>{{ preset.label }}</span>
              <span class="mono">{{ preset.rate }}%</span>
            </button>
          }
        </div>

        <div class="slider-block">
          <div class="slider-head">
            <label for="montant-input">Montant souhaité</label>
            <div class="input-unit">
              <input
                id="montant-input"
                type="number"
                class="mono"
                [ngModel]="montant()"
                (ngModelChange)="onMontantChange($event)"
                min="1000"
                max="5000000"
                step="1000" />
              <span>DH</span>
            </div>
          </div>
          <input
            type="range"
            class="bank-range"
            [ngModel]="montant()"
            (ngModelChange)="onMontantChange($event)"
            min="1000"
            max="5000000"
            step="1000" />
          <div class="range-limits mono">
            <span>1 000 DH</span>
            <span>5 000 000 DH</span>
          </div>
        </div>

        <div class="slider-block">
          <div class="slider-head">
            <label for="duree-input">Durée de remboursement</label>
            <div class="input-unit">
              <input
                id="duree-input"
                type="number"
                class="mono"
                [ngModel]="dureeMois()"
                (ngModelChange)="onDureeChange($event)"
                min="3"
                max="360"
                step="1" />
              <span>mois</span>
            </div>
          </div>
          <input
            type="range"
            class="bank-range"
            [ngModel]="dureeMois()"
            (ngModelChange)="onDureeChange($event)"
            min="3"
            max="360"
            step="1" />
          <div class="range-limits mono">
            <span>3 mois</span>
            <span>{{ (dureeMois() / 12) | number:'1.0-1' }} ans</span>
            <span>360 mois</span>
          </div>
        </div>

        @if (formError()) {
          <div class="alert alert-error">{{ formError() }}</div>
        }

        @if (createdReference()) {
          <div class="alert alert-success success-box">
            <div>
              <strong>Demande enregistrée</strong> — Référence
              <span class="mono">{{ createdReference() }}</span>
            </div>
            <a routerLink="/client/demandes" class="btn btn-dark btn-sm">Voir mes demandes</a>
          </div>
        }

        @if (!awaitingConfirmation()) {
          <button type="button" class="btn btn-primary btn-full" (click)="prepareConfirmation()">
            Vérifier et continuer
          </button>
        } @else {
          <div class="confirm-box">
            <p class="confirm-title">Confirmation du dépôt</p>
            <p class="confirm-desc">
              Vous allez soumettre une demande de
              <strong class="mono">{{ montant() | number:'1.2-2' }} DH</strong>
              sur <strong class="mono">{{ dureeMois() }} mois</strong>
              (mensualité indicative de <strong class="mono">{{ mensualite() | number:'1.2-2' }} DH/mois</strong>).
            </p>
            <div class="confirm-actions">
              <button
                type="button"
                class="btn btn-primary"
                [disabled]="submitting()"
                (click)="confirmSubmit()">
                {{ submitting() ? 'Envoi en cours…' : 'Confirmer le dépôt' }}
              </button>
              <button
                type="button"
                class="btn btn-beige"
                [disabled]="submitting()"
                (click)="awaitingConfirmation.set(false)">
                Modifier
              </button>
            </div>
          </div>
        }
      </section>

      <!-- Right: Dark Obsidian Simulation Summary -->
      <aside class="bank-card-dark sim-summary">
        <div class="sim-eyebrow">Simulation Indicative</div>
        <div class="sim-monthly">
          <span class="sim-monthly-label">Mensualité estimée</span>
          <div class="sim-monthly-value mono">
            {{ mensualite() | number:'1.2-2' }} <span>DH</span>
          </div>
        </div>

        <div class="sim-divider"></div>

        <div class="sim-metrics">
          <div class="sim-metric-row">
            <span>Capital emprunté</span>
            <strong class="mono">{{ montant() | number:'1.2-2' }} DH</strong>
          </div>
          <div class="sim-metric-row">
            <span>Intérêts estimés ({{ tauxAnnuel() }}% / an)</span>
            <strong class="mono">{{ interetsTotaux() | number:'1.2-2' }} DH</strong>
          </div>
          <div class="sim-metric-row total">
            <span>Coût total du crédit</span>
            <strong class="mono">{{ coutTotal() | number:'1.2-2' }} DH</strong>
          </div>
        </div>

        <div class="ratio-bar-wrap">
          <div class="ratio-bar">
            <div class="ratio-principal" [style.width.%]="principalPercent()"></div>
            <div class="ratio-interest" [style.width.%]="100 - principalPercent()"></div>
          </div>
          <div class="ratio-legend">
            <span><i class="dot dot-principal"></i> Capital ({{ principalPercent() | number:'1.0-0' }}%)</span>
            <span><i class="dot dot-interest"></i> Intérêts ({{ 100 - principalPercent() | number:'1.0-0' }}%)</span>
          </div>
        </div>

        <p class="sim-footnote">
          Simulation à titre indicatif. Le taux définitif et l’accord final sont validés par votre conseiller.
        </p>
      </aside>
    </div>
  `,
  styles: [`
    .sim-layout {
      display: grid;
      grid-template-columns: 1.25fr 0.95fr;
      gap: 1.5rem;
      align-items: start;
    }
    .section-heading {
      margin: 0 0 1.25rem;
      font-size: 1.05rem;
      font-weight: 700;
    }
    .preset-row {
      display: grid;
      grid-template-columns: repeat(3, 1fr);
      gap: 0.6rem;
      margin-bottom: 1.5rem;
    }
    .preset-pill {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 0.6rem 0.85rem;
      border-radius: var(--radius-sm);
      border: 1px solid var(--border-hairline);
      background: var(--bg-beige-subtle);
      font-family: inherit;
      font-size: 0.82rem;
      font-weight: 600;
      color: var(--text-secondary);
      cursor: pointer;
      transition: all 0.15s ease;
    }
    .preset-pill.active {
      background: var(--bg-obsidian);
      color: #FFFFFF;
      border-color: var(--bg-obsidian);
    }
    .slider-block {
      margin-bottom: 1.5rem;
    }
    .slider-head {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 0.6rem;
    }
    .slider-head label {
      font-size: 0.84rem;
      font-weight: 600;
      color: var(--text-secondary);
    }
    .input-unit {
      display: flex;
      align-items: center;
      gap: 0.45rem;
      border: 1px solid var(--border-strong);
      border-radius: var(--radius-sm);
      padding: 0.35rem 0.65rem;
      background: var(--bg-beige-subtle);
    }
    .input-unit input {
      width: 115px;
      border: none;
      background: transparent;
      text-align: right;
      font-size: 0.95rem;
      font-weight: 600;
      color: var(--text-primary);
    }
    .input-unit input:focus {
      outline: none;
    }
    .input-unit span {
      font-size: 0.78rem;
      font-weight: 600;
      color: var(--text-muted);
    }
    .bank-range {
      width: 100%;
      accent-color: var(--accent-cherry);
      cursor: pointer;
    }
    .range-limits {
      display: flex;
      justify-content: space-between;
      font-size: 0.74rem;
      color: var(--text-muted);
      margin-top: 0.25rem;
    }
    .btn-full {
      width: 100%;
      padding: 0.8rem 1.25rem;
    }
    .confirm-box {
      background: var(--bg-beige-subtle);
      border: 1px solid var(--border-strong);
      border-radius: var(--radius-md);
      padding: 1rem 1.15rem;
    }
    .confirm-title {
      margin: 0 0 0.35rem;
      font-weight: 700;
      font-size: 0.92rem;
    }
    .confirm-desc {
      margin: 0 0 0.9rem;
      font-size: 0.86rem;
      color: var(--text-secondary);
    }
    .confirm-actions {
      display: flex;
      gap: 0.65rem;
    }
    .success-box {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 0.75rem;
    }
    .sim-eyebrow {
      font-size: 0.72rem;
      text-transform: uppercase;
      letter-spacing: 0.1em;
      color: #A1A1AA;
      margin-bottom: 1rem;
    }
    .sim-monthly-label {
      font-size: 0.84rem;
      color: #D4D4D8;
    }
    .sim-monthly-value {
      font-size: 2.15rem;
      font-weight: 700;
      margin-top: 0.25rem;
      letter-spacing: -0.02em;
    }
    .sim-monthly-value span {
      font-size: 1rem;
      color: #A1A1AA;
      font-weight: 500;
    }
    .sim-divider {
      height: 1px;
      background: #27272A;
      margin: 1.35rem 0;
    }
    .sim-metrics {
      display: flex;
      flex-direction: column;
      gap: 0.75rem;
      font-size: 0.88rem;
    }
    .sim-metric-row {
      display: flex;
      justify-content: space-between;
      color: #D4D4D8;
    }
    .sim-metric-row.total {
      padding-top: 0.65rem;
      border-top: 1px dashed #27272A;
      color: #FFFFFF;
      font-size: 0.94rem;
    }
    .ratio-bar-wrap {
      margin-top: 1.5rem;
    }
    .ratio-bar {
      height: 8px;
      border-radius: 999px;
      overflow: hidden;
      display: flex;
      background: #27272A;
    }
    .ratio-principal {
      background: var(--accent-cherry);
    }
    .ratio-interest {
      background: var(--accent-violet);
    }
    .ratio-legend {
      display: flex;
      justify-content: space-between;
      margin-top: 0.55rem;
      font-size: 0.76rem;
      color: #A1A1AA;
    }
    .dot {
      display: inline-block;
      width: 8px;
      height: 8px;
      border-radius: 999px;
      margin-right: 0.35rem;
    }
    .dot-principal { background: var(--accent-cherry); }
    .dot-interest { background: var(--accent-violet); }
    .sim-footnote {
      margin: 1.35rem 0 0;
      font-size: 0.76rem;
      color: #71717A;
      line-height: 1.45;
    }
    @media (max-width: 900px) {
      .sim-layout {
        grid-template-columns: 1fr;
      }
    }
  `]
})
export class ClientSimulateurComponent {
  private readonly creditApi = inject(CreditApiService);

  readonly ratePresets = [
    { label: 'Immobilier', rate: 4.5 },
    { label: 'Personnel', rate: 5.5 },
    { label: 'Auto', rate: 6.5 }
  ];

  montant = signal(50000);
  dureeMois = signal(24);
  tauxAnnuel = signal(5.5);

  awaitingConfirmation = signal(false);
  submitting = signal(false);
  createdReference = signal<string | null>(null);
  formError = signal<string | null>(null);

  mensualite = computed(() => {
    const p = this.montant();
    const n = this.dureeMois();
    const r = this.tauxAnnuel() / 100 / 12;
    if (!p || !n || n <= 0) {
      return 0;
    }
    if (r === 0) {
      return p / n;
    }
    const factor = Math.pow(1 + r, n);
    return (p * r * factor) / (factor - 1);
  });

  coutTotal = computed(() => this.mensualite() * this.dureeMois());
  interetsTotaux = computed(() => Math.max(0, this.coutTotal() - this.montant()));
  principalPercent = computed(() => {
    const total = this.coutTotal();
    return total > 0 ? Math.min(100, (this.montant() / total) * 100) : 100;
  });

  onMontantChange(val: number): void {
    this.montant.set(Number(val) || 0);
  }

  onDureeChange(val: number): void {
    this.dureeMois.set(Number(val) || 0);
  }

  prepareConfirmation(): void {
    this.formError.set(null);
    this.createdReference.set(null);
    if (this.montant() < 1000 || this.montant() > 5000000) {
      this.formError.set('Le montant doit être compris entre 1 000 DH et 5 000 000 DH.');
      return;
    }
    if (this.dureeMois() < 3 || this.dureeMois() > 360) {
      this.formError.set('La durée doit être comprise entre 3 et 360 mois.');
      return;
    }
    this.awaitingConfirmation.set(true);
  }

  confirmSubmit(): void {
    this.submitting.set(true);
    this.formError.set(null);
    this.creditApi.submit(this.montant(), this.dureeMois()).subscribe({
      next: (created) => {
        this.submitting.set(false);
        this.awaitingConfirmation.set(false);
        this.createdReference.set(created.reference);
      },
      error: (err) => {
        this.submitting.set(false);
        this.formError.set(err?.error?.error ?? 'Impossible d’enregistrer la demande.');
      }
    });
  }
}
