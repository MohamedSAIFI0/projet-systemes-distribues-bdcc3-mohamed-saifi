import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  CreditChannel,
  CreditRequest,
  CreditStatus,
  DashboardStats,
  TelegramLinkCode,
  TelegramLinkStatus
} from '../models/credit.model';

@Injectable({ providedIn: 'root' })
export class CreditApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.gatewayUrl}/api/credits`;

  submit(montant: number, dureeMois: number): Observable<CreditRequest> {
    return this.http.post<CreditRequest>(this.baseUrl, { montant, dureeMois });
  }

  myRequests(): Observable<CreditRequest[]> {
    return this.http.get<CreditRequest[]>(`${this.baseUrl}/me`);
  }

  listAll(filters?: {
    statut?: CreditStatus | '';
    canal?: CreditChannel | '';
    from?: string;
    to?: string;
  }): Observable<CreditRequest[]> {
    let params = new HttpParams();
    if (filters?.statut) {
      params = params.set('statut', filters.statut);
    }
    if (filters?.canal) {
      params = params.set('canal', filters.canal);
    }
    if (filters?.from) {
      params = params.set('from', filters.from);
    }
    if (filters?.to) {
      params = params.set('to', filters.to);
    }
    return this.http.get<CreditRequest[]>(this.baseUrl, { params });
  }

  dashboard(from?: string, to?: string): Observable<DashboardStats> {
    let params = new HttpParams();
    if (from) {
      params = params.set('from', from);
    }
    if (to) {
      params = params.set('to', to);
    }
    return this.http.get<DashboardStats>(`${this.baseUrl}/dashboard`, { params });
  }

  decide(reference: string, statut: 'ACCEPTEE' | 'REFUSEE', motif: string): Observable<CreditRequest> {
    return this.http.post<CreditRequest>(`${this.baseUrl}/${reference}/decision`, { statut, motif });
  }

  generateTelegramLinkCode(): Observable<TelegramLinkCode> {
    return this.http.post<TelegramLinkCode>(`${this.baseUrl}/telegram/link-code`, {});
  }

  getTelegramLinkStatus(): Observable<TelegramLinkStatus> {
    return this.http.get<TelegramLinkStatus>(`${this.baseUrl}/telegram/link-status`);
  }

  unlinkTelegram(): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/telegram/link`);
  }
}
