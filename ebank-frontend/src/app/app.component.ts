import { CommonModule } from '@angular/common';
import { Component, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import {
  Bell,
  Check,
  FileText,
  LayoutDashboard,
  LogOut,
  Send,
  SlidersHorizontal,
  LucideAngularModule
} from 'lucide-angular';
import { Subscription, interval } from 'rxjs';
import { NotificationItem } from './models/credit.model';
import { AuthService } from './services/auth.service';
import { NotificationApiService } from './services/notification-api.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, RouterOutlet, RouterLink, RouterLinkActive, LucideAngularModule],
  templateUrl: './app.component.html',
  styleUrl: './app.component.css'
})
export class AppComponent implements OnInit, OnDestroy {
  readonly auth = inject(AuthService);
  private readonly notificationApi = inject(NotificationApiService);

  readonly icons = {
    Bell,
    Check,
    FileText,
    LayoutDashboard,
    LogOut,
    Send,
    SlidersHorizontal
  };

  unreadCount = signal(0);
  notifications = signal<NotificationItem[]>([]);
  notificationsOpen = signal(false);
  loadingNotifications = signal(false);

  private pollSub?: Subscription;

  ngOnInit(): void {
    if (this.auth.isClient()) {
      this.refreshUnreadCount();
      this.pollSub = interval(15000).subscribe(() => this.refreshUnreadCount());
    }
  }

  ngOnDestroy(): void {
    this.pollSub?.unsubscribe();
  }

  initials(): string {
    const parts = (this.auth.fullName || 'EB').trim().split(/\s+/);
    return parts.slice(0, 2).map((p) => p[0]?.toUpperCase() ?? '').join('');
  }

  roleLabel(): string {
    if (this.auth.isAdvisor()) {
      return 'Conseiller';
    }
    if (this.auth.isClient()) {
      return 'Client Privé';
    }
    return 'Utilisateur';
  }

  refreshUnreadCount(): void {
    if (!this.auth.isClient()) {
      return;
    }
    this.notificationApi.unreadCount().subscribe({
      next: (res) => this.unreadCount.set(res.unreadCount ?? 0)
    });
  }

  toggleNotifications(): void {
    const next = !this.notificationsOpen();
    this.notificationsOpen.set(next);
    if (next) {
      this.loadNotifications();
    }
  }

  closeNotifications(): void {
    this.notificationsOpen.set(false);
  }

  loadNotifications(): void {
    this.loadingNotifications.set(true);
    this.notificationApi.myNotifications().subscribe({
      next: (items) => {
        this.notifications.set(items);
        this.unreadCount.set(items.filter((i) => !i.read).length);
        this.loadingNotifications.set(false);
      },
      error: () => this.loadingNotifications.set(false)
    });
  }

  markRead(item: NotificationItem): void {
    if (item.read) {
      return;
    }
    this.notificationApi.markAsRead(item.id).subscribe({
      next: (updated) => {
        this.notifications.update((list) => list.map((n) => (n.id === updated.id ? updated : n)));
        this.unreadCount.update((c) => Math.max(0, c - 1));
      }
    });
  }
}
