import type { LeadStatus } from "../services/api";

export const STAGES: { key: LeadStatus; label: string; color: string }[] = [
  { key: "NEW", label: "New", color: "#4263EB" },
  { key: "CONTACTED", label: "Contacted", color: "#E08A00" },
  { key: "QUALIFIED", label: "Qualified", color: "#0E8F7E" },
  { key: "CONVERTED", label: "Converted", color: "#2B8A3E" },
  { key: "LOST", label: "Lost", color: "#868E96" },
];

export const stageOf = (s: LeadStatus) => STAGES.find((x) => x.key === s)!;

export const money = (v?: number | null) =>
  v == null ? "—" : new Intl.NumberFormat("en-IN", { style: "currency", currency: "INR", maximumFractionDigits: 0 }).format(v);

export const dateTime = (iso: string) =>
  new Date(iso).toLocaleString("en-IN", { day: "numeric", month: "short", hour: "numeric", minute: "2-digit" });

export const dateOnly = (iso: string) =>
  new Date(iso).toLocaleDateString("en-IN", { day: "numeric", month: "short", year: "numeric" });

/** value for <input type="datetime-local"> in local time */
export const toLocalInput = (d: Date) => {
  const p = (n: number) => String(n).padStart(2, "0");
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}T${p(d.getHours())}:${p(d.getMinutes())}`;
};

export const errorMessage = (e: unknown): string => {
  const msg = (e as { response?: { data?: { message?: string } } })?.response?.data?.message;
  return msg ?? "Something went wrong. Try again.";
};
