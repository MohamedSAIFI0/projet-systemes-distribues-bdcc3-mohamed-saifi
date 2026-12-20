import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  CreditRequest,
  NotificationItem,
  TelegramLinkCode,
  TelegramLinkStatus
} from '../../models/credit.model';
import { CreditApiService } from '../../services/credit-api.service';
import { NotificationApiService } from '../../services/notification-api.service';

@Component({
  selector: 'app-client-space',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './client-space.component.html',
  styleUrl: './client-space.component.css'
})
export class ClientSpaceComponent implements OnInit {
  private readonly creditApi = inject(CreditApiService);
  private readonly notificationApi = inject(NotificationApiService);

  montant = 50000;
  dureeMois = 24;
  awaitingConfirmation = signal(false);
  submitting = signal(false);
  createdReference = signal<string | null>(null);
  formError = signal<string | null>(null);

  requests = signal<CreditRequest[]>([]);
  notifications = signal<NotificationItem[]>([]);
  telegramStatus = signal<TelegramLinkStatus | null>(null);
  linkCode = signal<TelegramLinkCode | null>(null);
  loadingData = signal(false);

  ngOnInit(): void {
    this.refreshAll();
  }

  refreshAll(): void {
    this.loadingData.set(true);
    this.creditApi.myRequests().subscribe({
      next: (data) => {
        this.requests.set(data);
        this.loadingData.set(false);
      },
      error: () => this.loadingData.set(false)
    });

    this.creditApi.getTelegramLinkStatus().subscribe({
      next: (status) => this.telegramStatus.set(status)
    });

    this.notificationApi.myNotifications().subscribe({
      next: (items) => this.notifications.set(items)
    });
  }

  prepareConfirmation(): void {
    this.formError.set(null);
    this.createdReference.set(null);
    if (!this.montant || this.montant < 1000 || this.montant > 5000000) {
      this.formError.set('Le montant doit être compris entre 1 000 DH et 5 000 000 DH.');
      return;
    }
    if (!this.dureeMois || this.dureeMois < 3 || this.dureeMois > 360) {
      this.formError.set('La durée doit être comprise entre 3 et 360 mois.');
      return;
    }
    this.awaitingConfirmation.set(true);
  }

  cancelConfirmation(): void {
    this.awaitingConfirmation.set(false);
  }

  confirmSubmit(): void {
    this.submitting.set(true);
    this.formError.set(null);
    this.creditApi.submit(this.montant, this.dureeMois).subscribe({
      next: (created) => {
        this.submitting.set(false);
        this.awaitingConfirmation.set(false);
        this.createdReference.set(created.reference);
        this.refreshAll();
      },
      error: (err) => {
        this.submitting.set(false);
        this.formError.set(err?.error?.error ?? 'Impossible d’enregistrer la demande.');
      }
    });
  }

  generateTelegramCode(): void {
    this.creditApi.generateTelegramLinkCode().subscribe({
      next: (res) => this.linkCode.set(res)
    });
  }

  unlinkTelegram(): void {
    this.creditApi.unlinkTelegram().subscribe({
      next: () => {
        this.linkCode.set(null);
        this.refreshAll();
      }
    });
  }

  markNotificationRead(item: NotificationItem): void {
    if (item.read) {
      return;
    }
    this.notificationApi.markAsRead(item.id).subscribe({
      next: (updated) => {
        this.notifications.update((list) =>
          list.map((n) => (n.id === updated.id ? updated : n))
        );
      }
    });
  }

  unreadCount(): number {
    return this.notifications().filter((n) => !n.read).length;
  }
}
