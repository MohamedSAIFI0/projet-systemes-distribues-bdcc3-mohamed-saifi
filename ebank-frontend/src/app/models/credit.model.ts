export type CreditChannel = 'ANGULAR' | 'TELEGRAM';
export type CreditStatus = 'EN_ATTENTE' | 'ACCEPTEE' | 'REFUSEE';

export interface CreditRequest {
  reference: string;
  clientId: string;
  clientName: string;
  montant: number;
  dureeMois: number;
  canal: CreditChannel;
  statut: CreditStatus;
  motifDecision?: string;
  decidedBy?: string;
  createdAt: string;
  decidedAt?: string;
}

export interface DashboardStats {
  enAttente: number;
  acceptees: number;
  refusees: number;
  total: number;
  delaiMoyenSecondes: number;
  delaiMoyenMinutes: number;
  angularCount: number;
  telegramCount: number;
  from?: string;
  to?: string;
}

export interface TelegramLinkCode {
  code: string;
  expiresAt: string;
}

export interface TelegramLinkStatus {
  linked: boolean;
  telegramUsername?: string;
  linkedAt?: string;
  clientName?: string;
  pendingCode?: string;
  pendingCodeExpiresAt?: string;
}

export interface NotificationItem {
  id: number;
  eventId: string;
  reference: string;
  statut: string;
  motif?: string;
  message: string;
  montant?: number;
  dureeMois?: number;
  canal?: string;
  read: boolean;
  createdAt: string;
}

export interface AuditEntry {
  id: number;
  eventId: string;
  eventType: string;
  reference: string;
  clientName?: string;
  actor?: string;
  canal?: string;
  statut?: string;
  montant?: number;
  dureeMois?: number;
  motif?: string;
  occurredAt: string;
  recordedAt: string;
}
