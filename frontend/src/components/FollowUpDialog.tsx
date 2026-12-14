import { useEffect, useState } from "react";
import { Alert, Button, Dialog, DialogActions, DialogContent, DialogTitle, MenuItem, Stack, TextField } from "@mui/material";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api } from "../services/api";
import { errorMessage, fromLocalInput, toLocalInput } from "../utils/format";
import { useAuth } from "../hooks/useAuth";
import LoadingIndicator from "./LoadingIndicator";

const tomorrow9 = (timeZone: string) => {
  const parts = new Intl.DateTimeFormat("en-CA", { timeZone, year: "numeric", month: "2-digit", day: "2-digit" })
    .formatToParts(new Date());
  const part = (type: Intl.DateTimeFormatPartTypes) => Number(parts.find((p) => p.type === type)?.value);
  return toLocalInput(new Date(Date.UTC(part("year"), part("month") - 1, part("day") + 1, 9)), "UTC");
};

export default function FollowUpDialog({ open, leadId, onClose }: { open: boolean; leadId?: string; onClose: () => void }) {
  const { user } = useAuth();
  const timeZone = user?.timeZone ?? "America/New_York";
  const qc = useQueryClient();
  const [lead, setLead] = useState(leadId ?? "");
  const [title, setTitle] = useState("");
  const [due, setDue] = useState(tomorrow9(timeZone));
  const [error, setError] = useState("");

  const leads = useQuery({ queryKey: ["leads", "picker"], queryFn: () => api.leads({ size: 500 }), enabled: open && !leadId });

  useEffect(() => { if (open) { setLead(leadId ?? ""); setTitle(""); setDue(tomorrow9(timeZone)); setError(""); } }, [open, leadId, timeZone]);

  const save = useMutation({
    mutationFn: () => api.createFollowUp({ leadId: lead, title, dueAt: fromLocalInput(due, timeZone) }),
    onSuccess: () => { qc.invalidateQueries(); onClose(); },
    onError: (e) => setError(errorMessage(e)),
  });

  return (
    <Dialog open={open} onClose={onClose}>
      <DialogTitle sx={{ fontWeight: 800 }}>Add follow-up</DialogTitle>
      <DialogContent>
        <Stack spacing={2} sx={{ pt: 1 }}>
          {error && <Alert severity="error">{error}</Alert>}
          {!leadId && leads.isLoading && <LoadingIndicator />}
          {!leadId && leads.isError && <Alert severity="error">Could not load leads.</Alert>}
          {!leadId && (
            <TextField select label="Lead" value={lead} onChange={(e) => setLead(e.target.value)}>
              {leads.data?.items.map((l) => <MenuItem key={l.id} value={l.id}>{l.name}{l.company ? ` · ${l.company}` : ""}</MenuItem>)}
            </TextField>
          )}
          <TextField label="What needs to happen?" placeholder="Call to discuss the proposal" value={title} onChange={(e) => setTitle(e.target.value)} autoFocus />
          <TextField label="Due" type="datetime-local" value={due} onChange={(e) => setDue(e.target.value)} InputLabelProps={{ shrink: true }} />
        </Stack>
      </DialogContent>
      <DialogActions sx={{ px: 3, pb: 2 }}>
        <Button onClick={onClose}>Cancel</Button>
        <Button variant="contained" disabled={!lead || !title.trim() || !due || save.isPending} onClick={() => save.mutate()}>Add follow-up</Button>
      </DialogActions>
    </Dialog>
  );
}
