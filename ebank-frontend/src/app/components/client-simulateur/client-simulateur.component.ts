import { CommonModule } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ArrowRight, Check, LucideAngularModule } from 'lucide-angular';
import { CreditApiService } from '../../services/credit-api.service';

@Component({
  selector: 'app-client-simulateur',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, LucideAngularModule],
  template: `
    <div class="page-head">
      <div>
        <h1 class="page-title">Simulateur de crédit</h1>
        <p class="page-subtitle">Ajustez le montant et la durée pour estimer votre mensualité avant de déposer.</p>
      </div>
    </div>

    <div class="sim-grid">
      <!-- Left: Minimal Controls -->
      <section class="surface-card">
        <div class="segmented-track" role="tablist">
          @for (preset of ratePresets; track preset.label) {
            <button
              type="button"
              class="seg-item"
              [class.active]="tauxAnnuel() === preset.rate"
              (click)="tauxAnnuel.set(preset.rate)">
              <span>{{ preset.label }}</span>
              <span class="mono seg-rate">{{ preset.rate }}%</span>
            </button>
          }
        </div>

        <div class="slider-group">
          <div class="slider-top">
            <label for="montant-input">Montant souhaité</label>
            <div class="pill-input">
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
            class="range-track"
            [ngModel]="montant()"
            (ngModelChange)="onMontantChange($event)"
            min="1000"
            max="5000000"
            step="1000" />
          <div class="range-scale mono">
            <span>1 000 DH</span>
            <span>5 000 000 DH</span>
          </div>
        </div>

        <div class="slider-group">
          <div class="slider-top">
            <label for="duree-input">Durée de remboursement</label>
            <div class="pill-input">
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
            class="range-track"
            [ngModel]="dureeMois()"
            (ngModelChange)="onDureeChange($event)"
            min="3"
            max="360"
            step="1" />
          <div class="range-scale mono">
            <span>3 mois</span>
            <span>{{ (dureeMois() / 12) | number:'1.0-1' }} ans</span>
            <span>360 mois</span>
          </div>
        </div>

        @if (formError()) {
          <div class="notice notice-error">{{ formError() }}</div>
        }

        @if (createdReference()) {
          <div class="notice notice-success success-row">
            <div>
              Demande enregistrée · <span class="mono"><strong>{{ createdReference() }}</strong></span>
            </div>
            <a routerLink="/client/demandes" class="btn-inline primary">
              Voir mes demandes
              <lucide-icon [img]="icons.ArrowRight" [size]="14" />
            </a>
          </div>
        }

        @if (!awaitingConfirmation()) {
          <div class="action-row">
            <button type="button" class="btn-action btn-obsidian" (click)="prepareConfirmation()">
              Vérifier et continuer
              <lucide-icon [img]="icons.ArrowRight" [size]="15" />
            </button>
          </div>
        } @else {
          <div class="surface-beige confirm-panel">
            <p class="confirm-title">Confirmer le dépôt</p>
            <p class="confirm-copy">
              Demande de <strong class="mono">{{ montant() | number:'1.2-2' }} DH</strong>
              sur <strong class="mono">{{ dureeMois() }} mois</strong>
              (mensualité estimée : <strong class="mono">{{ mensualite() | number:'1.2-2' }} DH</strong>).
            </p>
            <div class="confirm-btns">
              <button
                type="button"
                class="btn-action btn-accent"
                [disabled]="submitting()"
                (click)="confirmSubmit()">
                <lucide-icon [img]="icons.Check" [size]="15" />
                {{ submitting() ? 'Envoi…' : 'Confirmer le dépôt' }}
              </button>
              <button
                type="button"
                class="btn-action btn-ghost"
                [disabled]="submitting()"
                (click)="awaitingConfirmation.set(false)">
                Modifier
              </button>
            </div>
          </div>
        }
      </section>

      <!-- Right: Matte Obsidian Summary -->
      <aside class="surface-obsidian summary-card">
        <div class="sum-eyebrow">Estimation mensuelle</div>
        <div class="sum-figure mono">
          {{ mensualite() | number:'1.2-2' }} <span>DH / mois</span>
        </div>

        <div class="sum-rule"></div>

        <div class="sum-rows">
          <div class="sum-row">
            <span>Capital emprunté</span>
            <strong class="mono">{{ montant() | number:'1.2-2' }} DH</strong>
          </div>
          <div class="sum-row">
            <span>Intérêts ({{ tauxAnnuel() }}% / an)</span>
            <strong class="mono">{{ interetsTotaux() | number:'1.2-2' }} DH</strong>
          </div>
          <div class="sum-row total">
            <span>Coût total</span>
            <strong class="mono">{{ coutTotal() | number:'1.2-2' }} DH</strong>
          </div>
        </div>

        <div class="bar-wrap">
          <div class="bar-track">
            <div class="bar-cap" [style.width.%]="principalPercent()"></div>
            <div class="bar-int" [style.width.%]="100 - principalPercent()"></div>
          </div>
          <div class="bar-legend">
            <span><i class="dot cap"></i>Capital {{ principalPercent() | number:'1.0-0' }}%</span>
            <span><i class="dot int"></i>Intérêts {{ 100 - principalPercent() | number:'1.0-0' }}%</span>
          </div>
        </div>
      </aside>
    </div>
  `,
  styles: [`
    .sim-grid {
      display: grid;
      grid-template-columns: 1.3fr 0.9fr;
      gap: 1.5rem;
      align-items: start;
    }
    .segmented-track {
      display: grid;
      grid-template-columns: repeat(3, 1fr);
      gap: 0.25rem;
      padding: 0.25rem;
      border-radius: 10px;
      background: var(--bg-beige);
      margin-bottom: 1.75rem;
    }
    .seg-item {
      display: flex;
      align-items: center;
      justify-content: center;
      gap: 0.45rem;
      height: 34px;
      border: none;
      border-radius: 8px;
      background: transparent;
      font-family: inherit;
      font-size: 0.8rem;
      font-weight: 600;
      color: var(--text-secondary);
      cursor: pointer;
      transition: all 0.15s ease;
    }
    .seg-item.active {
      background: var(--bg-surface);
      color: var(--text-primary);
      box-shadow: 0 1px 3px rgba(11, 11, 13, 0.08);
    }
    .seg-rate {
      font-size: 0.74rem;
      color: var(--accent-cherry);
    }
    .slider-group {
      margin-bottom: 1.65rem;
    }
    .slider-top {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 0.65rem;
    }
    .slider-top label {
      font-size: 0.82rem;
      font-weight: 600;
      color: var(--text-secondary);
    }
    .pill-input {
      display: flex;
      align-items: center;
      gap: 0.35rem;
      border: 1px solid var(--border-hairline);
      border-radius: 8px;
      padding: 0.35rem 0.7rem;
      background: var(--bg-beige-subtle);
    }
    .pill-input input {
      width: 110px;
      border: none;
      background: transparent;
      text-align: right;
      font-size: 0.92rem;
      font-weight: 600;
      color: var(--text-primary);
    }
    .pill-input input:focus { outline: none; }
    .pill-input span {
      font-size: 0.76rem;
      color: var(--text-muted);
      font-weight: 600;
    }
    .range-track {
      width: 100%;
      accent-color: var(--bg-obsidian);
      cursor: pointer;
    }
    .range-scale {
      display: flex;
      justify-content: space-between;
      font-size: 0.72rem;
      color: var(--text-muted);
      margin-top: 0.3rem;
    }
    .action-row {
      display: flex;
      justify-content: flex-end;
      padding-top: 0.5rem;
    }
    .confirm-panel {
      padding: 1.1rem 1.25rem;
    }
    .confirm-title {
      margin: 0 0 0.25rem;
      font-weight: 600;
      font-size: 0.9rem;
    }
    .confirm-copy {
      margin: 0 0 1rem;
      font-size: 0.84rem;
      color: var(--text-secondary);
    }
    .confirm-btns {
      display: flex;
      gap: 0.65rem;
    }
    .success-row {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 0.75rem;
    }
    .sum-eyebrow {
      font-size: 0.7rem;
      text-transform: uppercase;
      letter-spacing: 0.1em;
      color: #71717A;
      margin-bottom: 0.5rem;
    }
    .sum-figure {
      font-size: 2.1rem;
      font-weight: 700;
      letter-spacing: -0.03em;
    }
    .sum-figure span {
      font-size: 0.9rem;
      font-weight: 500;
      color: #71717A;
    }
    .sum-rule {
      height: 1px;
      background: #222226;
      margin: 1.35rem 0;
    }
    .sum-rows {
      display: flex;
      flex-direction: column;
      gap: 0.7rem;
      font-size: 0.85rem;
    }
    .sum-row {
      display: flex;
      justify-content: space-between;
      color: #A1A1AA;
    }
    .sum-row strong {
      color: #FAF8F5;
    }
    .sum-row.total {
      padding-top: 0.7rem;
      border-top: 1px dashed #27272A;
      font-size: 0.92rem;
    }
    .bar-wrap {
      margin-top: 1.5rem;
    }
    .bar-track {
      height: 6px;
      border-radius: 999px;
      overflow: hidden;
      display: flex;
      background: #222226;
    }
    .bar-cap { background: var(--accent-cherry); }
    .bar-int { background: var(--accent-violet); }
    .bar-legend {
      display: flex;
      justify-content: space-between;
      margin-top: 0.55rem;
      font-size: 0.74rem;
      color: #71717A;
    }
    .dot {
      display: inline-block;
      width: 7px;
      height: 7px;
      border-radius: 999px;
      margin-right: 0.35rem;
    }
    .dot.cap { background: var(--accent-cherry); }
    .dot.int { background: var(--accent-violet); }
    @media (max-width: 900px) {
      .sim-grid { grid-template-columns: 1fr; }
    }
  `]
})
export class ClientSimulateurComponent {
  private readonly creditApi = inject(CreditApiService);
  readonly icons = { ArrowRight, Check };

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
