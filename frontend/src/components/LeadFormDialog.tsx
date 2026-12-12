import { useEffect, useState } from "react";
import { Controller, useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { Alert, Button, Checkbox, Dialog, DialogActions, DialogContent, DialogTitle, FormControlLabel, MenuItem, Stack, TextField, Typography } from "@mui/material";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { api, type Lead, type LeadStatus } from "../services/api";
import { STAGES, errorMessage } from "../utils/format";
import { useAuth } from "../hooks/useAuth";

const schema = z.object({
  name: z.string().trim().min(1, "Enter a name"),
  company: z.string().optional(),
  email: z.string().email("Enter a valid email").or(z.literal("")),
  phone: z.string().optional(),
  source: z.string().optional(),
  sourceUrl: z.string().url("Enter a valid source URL").or(z.literal("")),
  emailOptIn: z.boolean(),
  whatsappOptIn: z.boolean(),
  value: z.string().refine((v) => v === "" || !Number.isNaN(Number(v)), "Enter a number"),
  status: z.string(),
  notes: z.string().optional(),
});
type Form = z.infer<typeof schema>;

const empty: Form = {
  name: "", company: "", email: "", phone: "", source: "", sourceUrl: "",
  emailOptIn: false, whatsappOptIn: false, value: "", status: "NEW", notes: "",
};

export default function LeadFormDialog({ open, lead, onClose }: { open: boolean; lead?: Lead | null; onClose: () => void }) {
  const { user } = useAuth();
  const qc = useQueryClient();
  const [error, setError] = useState("");
  const { register, handleSubmit, reset, control, formState: { errors } } = useForm<Form>({ resolver: zodResolver(schema), defaultValues: empty });

  useEffect(() => {
    if (!open) return;
    setError("");
    reset(lead ? {
      name: lead.name, company: lead.company ?? "", email: lead.email ?? "", phone: lead.phone ?? "", source: lead.source ?? "",
      sourceUrl: lead.sourceUrl ?? "", emailOptIn: lead.emailOptIn, whatsappOptIn: lead.whatsappOptIn,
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
              error={!!errors.sourceUrl} helperText={errors.sourceUrl?.message ?? "Keep the source for review and verification."} />
            <Typography variant="body2" color="text.secondary">
              Confirm consent only when the contact has explicitly agreed to receive that type of message.
            </Typography>
            <Stack direction={{ xs: "column", sm: "row" }}>
              <Controller name="emailOptIn" control={control} render={({ field }) =>
                <FormControlLabel control={<Checkbox checked={field.value} onChange={field.onChange} />} label="Email consent confirmed" />} />
              <Controller name="whatsappOptIn" control={control} render={({ field }) =>
                <FormControlLabel control={<Checkbox checked={field.value} onChange={field.onChange} />} label="WhatsApp consent confirmed" />} />
            </Stack>
            <Stack direction={{ xs: "column", sm: "row" }} spacing={2}>
              <TextField label={`Deal value (${user?.currency ?? "INR"})`} fullWidth {...register("value")}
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
