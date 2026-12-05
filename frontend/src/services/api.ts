import axios from "axios";

export type LeadStatus = "NEW" | "CONTACTED" | "QUALIFIED" | "CONVERTED" | "LOST";

export interface User { id: string; name: string; email: string; role: "ADMIN" | "MEMBER" }
export interface AuthResponse { token: string | null; user: User; organizationName: string }
export interface Lead {
  id: string; name: string; company?: string; email?: string; phone?: string; source?: string;
  status: LeadStatus; value?: number; notes?: string; createdAt: string; updatedAt: string;
}
export interface LeadInput {
  name: string; company?: string; email?: string; phone?: string; source?: string;
  value?: number | null; notes?: string; status?: LeadStatus;
}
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
    if (error.response?.status === 401 && !url.startsWith("/auth/login")) {
      localStorage.removeItem(TOKEN_KEY);
      if (location.pathname !== "/login") location.assign("/login");
    }
    return Promise.reject(error);
  },
);

export const api = {
  login: (b: { email: string; password: string }) => http.post<AuthResponse>("/auth/login", b).then((r) => r.data),
  register: (b: { organizationName: string; name: string; email: string; password: string }) =>
    http.post<AuthResponse>("/auth/register", b).then((r) => r.data),
  me: () => http.get<AuthResponse>("/auth/me").then((r) => r.data),

  team: () => http.get<User[]>("/users").then((r) => r.data),
  addMember: (b: { name: string; email: string; password: string; role: string }) =>
    http.post<User>("/users", b).then((r) => r.data),

  leads: (params: { q?: string; status?: string; page?: number; size?: number }) =>
    http.get<Page<Lead>>("/leads", { params }).then((r) => r.data),
  lead: (id: string) => http.get<Lead>(`/leads/${id}`).then((r) => r.data),
  createLead: (b: LeadInput) => http.post<Lead>("/leads", b).then((r) => r.data),
  updateLead: (id: string, b: LeadInput) => http.put<Lead>(`/leads/${id}`, b).then((r) => r.data),
  setStatus: (id: string, status: LeadStatus) => http.patch<Lead>(`/leads/${id}/status`, { status }).then((r) => r.data),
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

  dashboard: () => http.get<Dashboard>("/dashboard").then((r) => r.data),
};
