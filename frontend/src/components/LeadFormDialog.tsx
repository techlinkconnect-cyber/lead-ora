import { useEffect, useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { Alert, Button, Dialog, DialogActions, DialogContent, DialogTitle, MenuItem, Stack, TextField } from "@mui/material";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { api, type Lead, type LeadStatus } from "../services/api";
import { STAGES, errorMessage } from "../utils/format";
import { useAuth } from "../hooks/useAuth";

const isValidSourceUrl = (value: string) => {
  if (!value) return true;
  try {
    const url = new URL(/^www\./i.test(value) ? `https://${value}` : value);
    return url.protocol === "http:" || url.protocol === "https:";
  } catch {
    return false;
  }
};

const schema = z.object({
  name: z.string().trim().min(1, "Enter a name"),
  company: z.string().optional(),
  email: z.string().email("Enter a valid email").or(z.literal("")),
  phone: z.string().optional(),
  source: z.string().optional(),
  sourceUrl: z.string().trim().refine(isValidSourceUrl, "Enter a valid HTTP, HTTPS, or www URL"),
  value: z.string().refine((v) => v === "" || !Number.isNaN(Number(v)), "Enter a number"),
  status: z.string(),
  notes: z.string().optional(),
});
type Form = z.infer<typeof schema>;

const empty: Form = {
  name: "", company: "", email: "", phone: "", source: "", sourceUrl: "",
  value: "", status: "NEW", notes: "",
};

export default function LeadFormDialog({ open, lead, onClose }: { open: boolean; lead?: Lead | null; onClose: () => void }) {
  const { user } = useAuth();
  const qc = useQueryClient();
  const [error, setError] = useState("");
  const { register, handleSubmit, reset, formState: { errors } } = useForm<Form>({ resolver: zodResolver(schema), defaultValues: empty });

  useEffect(() => {
    if (!open) return;
    setError("");
    reset(lead ? {
      name: lead.name, company: lead.company ?? "", email: lead.email ?? "", phone: lead.phone ?? "", source: lead.source ?? "",
      sourceUrl: lead.sourceUrl ?? "",
      value: lead.value != null ? String(lead.value) : "", status: lead.status, notes: lead.notes ?? "",
    } : empty);
  }, [open, lead, reset]);

  const save = useMutation({
    mutationFn: (f: Form) => {
      const body = { ...f, value: f.value === "" ? null : Number(f.value), status: f.status as LeadStatus };
      return lead ? api.updateLead(lead.id, body) : api.createLead(body);
    },
    onSuccess: () => { qc.invalidateQueries(); onClose(); },
    onError: (e) => setError(errorMessage(e)),
  });

  return (
    <Dialog open={open} onClose={onClose}>
      <form onSubmit={handleSubmit((f) => save.mutate(f))} noValidate>
        <DialogTitle sx={{ fontWeight: 800 }}>{lead ? "Edit lead" : "Add lead"}</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ pt: 1 }}>
            {error && <Alert severity="error">{error}</Alert>}
            <TextField label="Name" autoFocus {...register("name")} error={!!errors.name} helperText={errors.name?.message} />
            <Stack direction={{ xs: "column", sm: "row" }} spacing={2}>
              <TextField label="Company" fullWidth {...register("company")} />
              <TextField label="Source" fullWidth placeholder="Website, referral, event" {...register("source")} />
            </Stack>
            <Stack direction={{ xs: "column", sm: "row" }} spacing={2}>
              <TextField label="Email" fullWidth {...register("email")} error={!!errors.email} helperText={errors.email?.message} />
              <TextField label="Phone" fullWidth {...register("phone")} />
            </Stack>
            <TextField label="Source URL" placeholder="https://example.com/business-profile" {...register("sourceUrl")}
              error={!!errors.sourceUrl} helperText={errors.sourceUrl?.message ?? "Enter an HTTP(S) or www address for review and verification."} />
            <Stack direction={{ xs: "column", sm: "row" }} spacing={2}>
              <TextField label={`Deal value (${user?.currency ?? "USD"})`} fullWidth {...register("value")}
                error={!!errors.value} helperText={errors.value?.message ?? "Entered and displayed in your account currency."} />
              <TextField select label="Stage" fullWidth defaultValue={lead?.status ?? "NEW"} {...register("status")}>
                {STAGES.map((s) => <MenuItem key={s.key} value={s.key}>{s.label}</MenuItem>)}
              </TextField>
            </Stack>
            <TextField label="Notes" multiline minRows={3} {...register("notes")} />
          </Stack>
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={onClose}>Cancel</Button>
          <Button type="submit" variant="contained" disabled={save.isPending}>{lead ? "Save changes" : "Add lead"}</Button>
        </DialogActions>
      </form>
    </Dialog>
  );
}
