import { CommonModule } from '@angular/common';
import { Component, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Check, History, RotateCcw, SlidersHorizontal, X, LucideAngularModule } from 'lucide-angular';
import { Subscription, interval } from 'rxjs';
import {
  AuditEntry,
  CreditChannel,
  CreditRequest,
  CreditStatus,
  DashboardStats
} from '../../models/credit.model';
import { AuditApiService } from '../../services/audit-api.service';
import { CreditApiService } from '../../services/credit-api.service';

@Component({
  selector: 'app-advisor-dashboard',
  standalone: true,
  imports: [CommonModule, FormsModule, LucideAngularModule],
  templateUrl: './advisor-dashboard.component.html',
  styleUrl: './advisor-dashboard.component.css'
})
export class AdvisorDashboardComponent implements OnInit, OnDestroy {
  private readonly creditApi = inject(CreditApiService);
  private readonly auditApi = inject(AuditApiService);

  readonly icons = { Check, History, RotateCcw, SlidersHorizontal, X };

  fromDate = '';
  toDate = '';
  statusFilter: CreditStatus | '' = '';
  channelFilter: CreditChannel | '' = '';

  dashboard = signal<DashboardStats | null>(null);
  requests = signal<CreditRequest[]>([]);

  selectedRequest = signal<CreditRequest | null>(null);
  decisionStatus: 'ACCEPTEE' | 'REFUSEE' = 'ACCEPTEE';
  decisionMotif = '';
  decisionError = signal<string | null>(null);
  savingDecision = signal(false);

  auditReference = signal<string | null>(null);
  auditEntries = signal<AuditEntry[]>([]);
  auditError = signal<string | null>(null);
  loadingAudit = signal(false);

  private pollSub?: Subscription;

  ngOnInit(): void {
    this.loadData();
    this.pollSub = interval(20000).subscribe(() => this.loadData());
  }

  ngOnDestroy(): void {
    this.pollSub?.unsubscribe();
  }

  setStatusFilter(status: CreditStatus | ''): void {
    this.statusFilter = status;
    this.loadData();
  }

  loadData(): void {
    this.creditApi.dashboard(this.fromDate || undefined, this.toDate || undefined).subscribe({
      next: (stats) => this.dashboard.set(stats)
    });

    this.creditApi
      .listAll({
        statut: this.statusFilter,
        canal: this.channelFilter,
        from: this.fromDate || undefined,
        to: this.toDate || undefined
      })
      .subscribe({
        next: (rows) => this.requests.set(rows)
      });
  }

  resetFilters(): void {
    this.fromDate = '';
    this.toDate = '';
    this.statusFilter = '';
    this.channelFilter = '';
    this.loadData();
  }

  openDecision(request: CreditRequest): void {
    this.selectedRequest.set(request);
    this.decisionStatus = 'ACCEPTEE';
    this.decisionMotif = '';
    this.decisionError.set(null);
  }

  cancelDecision(): void {
    this.selectedRequest.set(null);
    this.decisionError.set(null);
  }

  submitDecision(): void {
    const target = this.selectedRequest();
    if (!target) {
      return;
    }
    if (this.decisionMotif.trim().length < 3) {
      this.decisionError.set('Veuillez renseigner un motif d’au moins 3 caractères.');
      return;
    }
    this.savingDecision.set(true);
    this.decisionError.set(null);

    this.creditApi.decide(target.reference, this.decisionStatus, this.decisionMotif.trim()).subscribe({
      next: () => {
        this.savingDecision.set(false);
        this.selectedRequest.set(null);
        this.loadData();
        if (this.auditReference() === target.reference) {
          this.loadAudit(target.reference);
        }
      },
      error: (err) => {
        this.savingDecision.set(false);
        this.decisionError.set(err?.error?.error ?? 'Erreur lors de l’enregistrement de la décision.');
      }
    });
  }

  loadAudit(reference: string): void {
    this.auditReference.set(reference);
    this.auditError.set(null);
    this.loadingAudit.set(true);
    this.auditApi.byReference(reference).subscribe({
      next: (entries) => {
        this.auditEntries.set(entries);
        this.loadingAudit.set(false);
      },
      error: () => {
        this.auditError.set('Service d’audit indisponible.');
        this.loadingAudit.set(false);
      }
    });
  }

  closeAudit(): void {
    this.auditReference.set(null);
    this.auditEntries.set([]);
    this.auditError.set(null);
  }
}
