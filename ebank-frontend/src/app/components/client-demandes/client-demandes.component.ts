import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CreditRequest } from '../../models/credit.model';
import { CreditApiService } from '../../services/credit-api.service';

@Component({
  selector: 'app-client-demandes',
  standalone: true,
  imports: [CommonModule, RouterLink],
  template: `
    <div class="page-header header-flex">
      <div>
        <div class="page-eyebrow">Suivi de Dossiers</div>
        <h1 class="page-title">Mes Demandes de Crédit</h1>
        <p class="page-subtitle">Consultez l’état d’avancement et les décisions de votre conseiller.</p>
      </div>
      <a routerLink="/client/simulateur" class="btn btn-primary">Nouvelle demande</a>
    </div>

    <section class="bank-card">
      @if (loading()) {
        <p class="empty-state">Chargement de vos dossiers…</p>
      } @else if (requests().length === 0) {
        <div class="empty-state">
          <p>Vous n’avez encore déposé aucune demande de crédit.</p>
          <a routerLink="/client/simulateur" class="btn btn-dark btn-sm">Simuler un crédit</a>
        </div>
      } @else {
        <div class="table-wrap">
          <table class="bank-table">
            <thead>
              <tr>
                <th>Référence</th>
                <th>Date de dépôt</th>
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
                  <td>{{ req.createdAt | date:'dd/MM/yyyy HH:mm' }}</td>
                  <td class="mono"><strong>{{ req.montant | number:'1.2-2' }} DH</strong></td>
                  <td class="mono">{{ req.dureeMois }} mois</td>
                  <td>
                    <span
                      class="badge"
                      [ngClass]="{
                        'badge-pending': req.statut === 'EN_ATTENTE',
                        'badge-accepted': req.statut === 'ACCEPTEE',
                        'badge-refused': req.statut === 'REFUSEE'
                      }">
                      {{ req.statut }}
                    </span>
                  </td>
                  <td class="motif-cell">{{ req.motifDecision || 'En cours d’étude' }}</td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      }
    </section>
  `,
  styles: [`
    .header-flex {
      display: flex;
      align-items: flex-end;
      justify-content: space-between;
      gap: 1rem;
      flex-wrap: wrap;
    }
    .ref-cell {
      font-weight: 600;
      font-size: 0.84rem;
    }
    .motif-cell {
      color: var(--text-secondary);
      max-width: 280px;
    }
    .empty-state {
      text-align: center;
      padding: 2.5rem 1rem;
      color: var(--text-muted);
    }
  `]
})
export class ClientDemandesComponent implements OnInit {
  private readonly creditApi = inject(CreditApiService);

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
