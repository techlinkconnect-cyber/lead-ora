import axios from "axios";

export type LeadStatus = "NEW" | "CONTACTED" | "QUALIFIED" | "CONVERTED" | "LOST";
export type BusinessVerificationStatus = "UNVERIFIED" | "VERIFIED" | "NEEDS_REVIEW";

export interface User {
  id: string; name: string; email: string; role: "ADMIN" | "MEMBER"; currency: string; timeZone: string;
}
export interface AuthResponse { token: string | null; user: User; organizationName: string; platformAdmin: boolean }
export interface PlatformAdmin { name: string; email: string; company: string; role: string }
export interface Lead {
  id: string; name: string; company?: string; email?: string; phone?: string; source?: string;
  sourceUrl?: string; verificationStatus: BusinessVerificationStatus; verifiedAt?: string; verifiedBy?: string;
  verificationNotes?: string; emailOptIn: boolean; emailOptInAt?: string;
  whatsappOptIn: boolean; whatsappOptInAt?: string;
  status: LeadStatus; value?: number; notes?: string; createdAt: string; updatedAt: string;
}
export interface LeadInput {
  name: string; company?: string; email?: string; phone?: string; source?: string;
  sourceUrl?: string; emailOptIn?: boolean; whatsappOptIn?: boolean;
  value?: number | null; notes?: string; status?: LeadStatus;
}
export interface LeadScore { score: number; category: string; factors: string[]; explanation: string }
export interface Page<T> { items: T[]; total: number; page: number; size: number }
export interface ImportResult { imported: number; skipped: number; errors: string[] }
export interface FollowUp {
  id: string; leadId: string; leadName: string; title: string; dueAt: string; completed: boolean; completedAt?: string;
}
export interface Dashboard {
  totalLeads: number; byStatus: Record<LeadStatus, number>; conversionRate: number;
  pendingFollowUps: number; overdueFollowUps: number; dueToday: number;
  pipelineValue: number; convertedValue: number;
}
export interface Notification { id: string; followUpId: string; title: string; createdAt: string; readAt?: string }
export interface OutboundMessage {
  id: string; channel: "EMAIL" | "WHATSAPP"; status: "PENDING" | "SENT" | "FAILED";
  providerMessageId?: string; errorCode?: string; createdAt: string;
}
export interface MessagingConfig { emailConfigured: boolean; whatsappConfigured: boolean }

export const TOKEN_KEY = "leadora.token";

const http = axios.create({ baseURL: "/api" });

http.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY);
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

http.interceptors.response.use(
  (r) => r,
  (error) => {
    const url: string = error.config?.url ?? "";
    if (error.response?.status === 401 && !url.startsWith("/auth/login") && !url.startsWith("/auth/region-currency")) {
      localStorage.removeItem(TOKEN_KEY);
      if (location.pathname !== "/login") location.assign("/login");
    }
    return Promise.reject(error);
  },
);

export const api = {
  login: (b: { email: string; password: string }) => http.post<AuthResponse>("/auth/login", b).then((r) => r.data),
  requestPasswordReset: (email: string) => http.post<{ message: string }>("/auth/password-reset/request", { email }).then((r) => r.data),
  confirmPasswordReset: (token: string, password: string) =>
    http.post<{ message: string }>("/auth/password-reset/confirm", { token, password }).then((r) => r.data),
  updatePreferences: (b: { currency: string; timeZone: string }) =>
    http.patch<User>("/auth/preferences", b).then((r) => r.data),
  regionCurrency: (region: string) =>
    http.get<{ currency: string }>("/auth/region-currency", { params: { region } }).then((r) => r.data),
  register: (b: { organizationName: string; name: string; email: string; password: string; currency: string; timeZone: string }) =>
    http.post<AuthResponse>("/auth/register", b).then((r) => r.data),
  me: () => http.get<AuthResponse>("/auth/me").then((r) => r.data),
  sendSupportRequest: (b: { subject: string; message: string }) => http.post<void>("/support", b),
  platformAdmins: (page: number, size: number) =>
    http.get<Page<PlatformAdmin>>("/platform/admins", { params: { page, size } }).then((r) => r.data),

  updateOrganization: (name: string) =>
    http.patch<{ name: string }>("/organization", { name }).then((r) => r.data),
  team: () => http.get<User[]>("/users").then((r) => r.data),
  addMember: (b: { name: string; email: string; password: string; role: string }) =>
    http.post<User>("/users", b).then((r) => r.data),
  updateMember: (id: string, b: { name: string; email: string; role: string }) =>
    http.patch<User>(`/users/${id}`, b).then((r) => r.data),
  deleteMember: (id: string) => http.delete(`/users/${id}`),

  leads: (params: { q?: string; status?: string; verificationStatus?: BusinessVerificationStatus; page?: number; size?: number }) =>
    http.get<Page<Lead>>("/leads", { params }).then((r) => r.data),
  lead: (id: string) => http.get<Lead>(`/leads/${id}`).then((r) => r.data),
  createLead: (b: LeadInput) => http.post<Lead>("/leads", b).then((r) => r.data),
  updateLead: (id: string, b: LeadInput) => http.put<Lead>(`/leads/${id}`, b).then((r) => r.data),
  setStatus: (id: string, status: LeadStatus) => http.patch<Lead>(`/leads/${id}/status`, { status }).then((r) => r.data),
  setVerification: (id: string, status: BusinessVerificationStatus, notes?: string) =>
    http.patch<Lead>(`/leads/${id}/verification`, { status, notes }).then((r) => r.data),
  leadScore: (id: string) => http.get<LeadScore>(`/leads/${id}/score`).then((r) => r.data),
  deleteLead: (id: string) => http.delete(`/leads/${id}`),
  importLeads: (file: File) => {
    const fd = new FormData();
    fd.append("file", file);
    return http.post<ImportResult>("/leads/import", fd).then((r) => r.data);
  },

  followUps: (filter: string) => http.get<FollowUp[]>("/follow-ups", { params: { filter } }).then((r) => r.data),
  leadFollowUps: (id: string) => http.get<FollowUp[]>(`/leads/${id}/follow-ups`).then((r) => r.data),
  createFollowUp: (b: { leadId: string; title: string; dueAt: string }) =>
    http.post<FollowUp>("/follow-ups", b).then((r) => r.data),
  completeFollowUp: (id: string) => http.patch<FollowUp>(`/follow-ups/${id}/complete`).then((r) => r.data),
  reopenFollowUp: (id: string) => http.patch<FollowUp>(`/follow-ups/${id}/reopen`).then((r) => r.data),
  deleteFollowUp: (id: string) => http.delete(`/follow-ups/${id}`),

  notifications: () => http.get<Notification[]>("/notifications").then((r) => r.data),
  markNotificationRead: (id: string) => http.patch<Notification>(`/notifications/${id}/read`).then((r) => r.data),

  messagingConfig: () => http.get<MessagingConfig>("/messaging/config").then((r) => r.data),
  messageHistory: (leadId: string) => http.get<OutboundMessage[]>(`/leads/${leadId}/messages`).then((r) => r.data),
  sendMessage: (leadId: string, body: { channel: "EMAIL" | "WHATSAPP"; message: string; templateName?: string; templateLanguage?: string }) =>
    http.post<OutboundMessage>(`/leads/${leadId}/messages`, body).then((r) => r.data),

  dashboard: () => http.get<Dashboard>("/dashboard").then((r) => r.data),
};
