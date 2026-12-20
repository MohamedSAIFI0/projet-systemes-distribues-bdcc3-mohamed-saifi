import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Plus, LucideAngularModule } from 'lucide-angular';
import { CreditRequest } from '../../models/credit.model';
import { CreditApiService } from '../../services/credit-api.service';

@Component({
  selector: 'app-client-demandes',
  standalone: true,
  imports: [CommonModule, RouterLink, LucideAngularModule],
  template: `
    <div class="page-head">
      <div>
        <h1 class="page-title">Mes Demandes</h1>
        <p class="page-subtitle">Historique de vos dossiers et décisions associées.</p>
      </div>
      <a routerLink="/client/simulateur" class="btn-action btn-obsidian">
        <lucide-icon [img]="icons.Plus" [size]="15" />
        Nouvelle demande
      </a>
    </div>

    <section class="surface-card table-card">
      @if (loading()) {
        <p class="empty-state">Chargement…</p>
      } @else if (requests().length === 0) {
        <div class="empty-state">
          <p>Aucune demande de crédit enregistrée.</p>
          <a routerLink="/client/simulateur" class="btn-action btn-ghost btn-compact">Simuler un crédit</a>
        </div>
      } @else {
        <div class="table-wrap">
          <table class="ledger">
            <thead>
              <tr>
                <th>Référence</th>
                <th>Date</th>
                <th>Montant</th>
                <th>Durée</th>
                <th>Statut</th>
                <th>Motif</th>
              </tr>
            </thead>
            <tbody>
              @for (req of requests(); track req.reference) {
                <tr>
                  <td class="mono ref-cell">{{ req.reference }}</td>
                  <td class="muted">{{ req.createdAt | date:'dd/MM/yyyy · HH:mm' }}</td>
                  <td class="mono"><strong>{{ req.montant | number:'1.2-2' }} DH</strong></td>
                  <td class="mono">{{ req.dureeMois }} mois</td>
                  <td>
                    <span
                      class="status-pill"
                      [ngClass]="{
                        'status-pending': req.statut === 'EN_ATTENTE',
                        'status-accepted': req.statut === 'ACCEPTEE',
                        'status-refused': req.statut === 'REFUSEE'
                      }">
                      <span class="status-dot"></span>
                      {{ req.statut }}
                    </span>
                  </td>
                  <td class="muted">{{ req.motifDecision || 'En cours d’étude' }}</td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      }
    </section>
  `,
  styles: [`
    .table-card { padding: 0.5rem 0; }
    .ref-cell { font-weight: 600; font-size: 0.82rem; }
    .muted { color: var(--text-secondary); }
    .empty-state {
      text-align: center;
      padding: 3rem 1rem;
      color: var(--text-muted);
    }
  `]
})
export class ClientDemandesComponent implements OnInit {
  private readonly creditApi = inject(CreditApiService);
  readonly icons = { Plus };

  requests = signal<CreditRequest[]>([]);
  loading = signal(true);

  ngOnInit(): void {
    this.creditApi.myRequests().subscribe({
      next: (data) => {
        this.requests.set(data);
        this.loading.set(false);
      },
      error: () => this.loading.set(false)
    });
  }
}
