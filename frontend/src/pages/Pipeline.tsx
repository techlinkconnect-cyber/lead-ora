import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { Alert, Box, Typography } from "@mui/material";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import PageHeader from "../components/PageHeader";
import LoadingIndicator from "../components/LoadingIndicator";
import { api, type Lead, type LeadStatus, type Page } from "../services/api";
import { STAGES, money } from "../utils/format";
import { useAuth } from "../hooks/useAuth";

const KEY = ["leads", "board"];

export default function Pipeline() {
  const { user } = useAuth();
  const nav = useNavigate();
  const qc = useQueryClient();
  const [over, setOver] = useState<LeadStatus | null>(null);
  const { data, isLoading, isError } = useQuery({ queryKey: KEY, queryFn: () => api.leads({ size: 500 }) });

  const move = useMutation({
    mutationFn: ({ id, status }: { id: string; status: LeadStatus }) => api.setStatus(id, status),
    onMutate: async ({ id, status }) => {
      await qc.cancelQueries({ queryKey: KEY });
      const prev = qc.getQueryData<Page<Lead>>(KEY);
      if (prev) qc.setQueryData<Page<Lead>>(KEY, { ...prev, items: prev.items.map((l) => (l.id === id ? { ...l, status } : l)) });
      return { prev };
    },
    onError: (_e, _v, ctx) => { if (ctx?.prev) qc.setQueryData(KEY, ctx.prev); },
    onSettled: () => qc.invalidateQueries(),
  });

  const drop = (e: React.DragEvent, status: LeadStatus) => {
    e.preventDefault(); setOver(null);
    const id = e.dataTransfer.getData("text/plain");
    const lead = data?.items.find((l) => l.id === id);
    if (lead && lead.status !== status) move.mutate({ id, status });
  };

  return (
    <>
      <PageHeader title="Pipeline" subtitle="Drag a lead to move it to the next stage" />
      {isLoading ? <LoadingIndicator /> : isError ? <Alert severity="error">Could not load the pipeline.</Alert> : <div className="board">
        {STAGES.map((s) => {
          const items = (data?.items ?? []).filter((l) => l.status === s.key);
          const total = items.reduce((sum, l) => sum + (l.value ?? 0), 0);
          return (
            <div key={s.key} className={`lane${over === s.key ? " over" : ""}`}
              onDragOver={(e) => { e.preventDefault(); setOver(s.key); }} onDragLeave={() => setOver(null)} onDrop={(e) => drop(e, s.key)}>
              <Box sx={{ borderTop: `4px solid ${s.color}`, bgcolor: "#fff", borderRadius: 1, px: 1.5, py: 1, mb: 1.5 }}>
                <Typography sx={{ fontWeight: 800 }}>{s.label} <Box component="span" sx={{ color: "text.secondary", fontWeight: 600 }}>{items.length}</Box></Typography>
                <Typography variant="caption" color="text.secondary">{money(total, user?.currency)}</Typography>
              </Box>
              {items.map((l) => (
                <div key={l.id} className="card" draggable onDragStart={(e) => e.dataTransfer.setData("text/plain", l.id)} onClick={() => nav(`/leads/${l.id}`)}>
                  <Typography sx={{ fontWeight: 700, fontSize: 14 }}>{l.name}</Typography>
                  {l.company && <Typography variant="body2" color="text.secondary">{l.company}</Typography>}
                  {l.value != null && <Typography variant="body2" sx={{ mt: 0.5, fontWeight: 600 }}>{money(l.value, user?.currency)}</Typography>}
                </div>
              ))}
              {!items.length && <Typography variant="body2" color="text.secondary" sx={{ p: 1 }}>No leads in this stage</Typography>}
            </div>
          );
        })}
      </div>}
    </>
  );
}
