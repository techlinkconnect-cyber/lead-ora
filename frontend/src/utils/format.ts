import type { LeadStatus } from "../services/api";

export const STAGES: { key: LeadStatus; label: string; color: string }[] = [
  { key: "NEW", label: "New", color: "#4263EB" },
  { key: "CONTACTED", label: "Contacted", color: "#E08A00" },
  { key: "QUALIFIED", label: "Qualified", color: "#0E8F7E" },
  { key: "CONVERTED", label: "Converted", color: "#2B8A3E" },
  { key: "LOST", label: "Lost", color: "#868E96" },
];

export const stageOf = (s: LeadStatus) => STAGES.find((x) => x.key === s)!;

export const money = (v: number | null | undefined, currency = "INR", locale = navigator.language) =>
  v == null ? "—" : new Intl.NumberFormat(locale, { style: "currency", currency, maximumFractionDigits: 0 }).format(v);

export const dateTime = (iso: string, timeZone = "Asia/Kolkata", locale = navigator.language) =>
  new Date(iso).toLocaleString(locale, { timeZone, day: "numeric", month: "short", hour: "numeric", minute: "2-digit" });

export const dateOnly = (iso: string, timeZone = "Asia/Kolkata", locale = navigator.language) =>
  new Date(iso).toLocaleDateString(locale, { timeZone, day: "numeric", month: "short", year: "numeric" });

export const toLocalInput = (date: Date, timeZone: string) => {
  const parts = new Intl.DateTimeFormat("en-CA", {
    timeZone, year: "numeric", month: "2-digit", day: "2-digit",
    hour: "2-digit", minute: "2-digit", hourCycle: "h23",
  }).formatToParts(date);
  const part = (type: Intl.DateTimeFormatPartTypes) => parts.find((p) => p.type === type)?.value ?? "";
  return `${part("year")}-${part("month")}-${part("day")}T${part("hour")}:${part("minute")}`;
};

export const fromLocalInput = (value: string, timeZone: string) => {
  const match = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})$/.exec(value);
  if (!match) throw new RangeError("Invalid local date and time");
  const [, year, month, day, hour, minute] = match.map(Number);
  const target = Date.UTC(year, month - 1, day, hour, minute);
  let timestamp = target;
  for (let i = 0; i < 3; i += 1) {
    const parts = new Intl.DateTimeFormat("en-CA", {
      timeZone, year: "numeric", month: "2-digit", day: "2-digit",
      hour: "2-digit", minute: "2-digit", second: "2-digit", hourCycle: "h23",
    }).formatToParts(new Date(timestamp));
    const part = (type: Intl.DateTimeFormatPartTypes) => Number(parts.find((p) => p.type === type)?.value);
    const represented = Date.UTC(part("year"), part("month") - 1, part("day"), part("hour"), part("minute"), part("second"));
    timestamp -= represented - target;
  }
  return new Date(timestamp).toISOString();
};

export const errorMessage = (e: unknown): string => {
  const msg = (e as { response?: { data?: { message?: string } } })?.response?.data?.message;
  return msg ?? "Something went wrong. Try again.";
};
