import { useState } from "react";
import { Link as RouterLink, useNavigate, useParams } from "react-router-dom";
import { Box, Button, Link, MenuItem, Paper, TextField, Typography } from "@mui/material";
import EditIcon from "@mui/icons-material/EditOutlined";
import DeleteIcon from "@mui/icons-material/DeleteOutline";
import AddIcon from "@mui/icons-material/Add";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import PageHeader from "../components/PageHeader";
import LeadFormDialog from "../components/LeadFormDialog";
import FollowUpDialog from "../components/FollowUpDialog";
import FollowUpList from "../components/FollowUpList";
import { api, type LeadStatus } from "../services/api";
import { STAGES, dateOnly, money } from "../utils/format";

function Field({ label, children }: { label: string; children?: React.ReactNode }) {
  return (
    <Box sx={{ mb: 2 }}>
      <Typography color="text.secondary" sx={{ fontSize: 13, fontWeight: 600 }}>{label}</Typography>
      <Typography sx={{ whiteSpace: "pre-wrap" }}>{children || "—"}</Typography>
    </Box>
  );
}

export default function LeadDetail() {
  const { id = "" } = useParams();
  const nav = useNavigate();
  const qc = useQueryClient();
  const [editing, setEditing] = useState(false);
  const [adding, setAdding] = useState(false);

  const lead = useQuery({ queryKey: ["lead", id], queryFn: () => api.lead(id) });
  const fups = useQuery({ queryKey: ["leadFollowups", id], queryFn: () => api.leadFollowUps(id) });
  const status = useMutation({ mutationFn: (s: LeadStatus) => api.setStatus(id, s), onSuccess: () => qc.invalidateQueries() });
  const remove = useMutation({ mutationFn: () => api.deleteLead(id), onSuccess: () => { qc.invalidateQueries(); nav("/leads"); } });

  const l = lead.data;
  if (lead.isError) return <Typography>This lead no longer exists. <Link component={RouterLink} to="/leads">Back to leads</Link></Typography>;
  if (!l) return null;

  return (
    <>
      <PageHeader
        title={l.name} subtitle={l.company}
        actions={<>
          <Button startIcon={<EditIcon />} variant="outlined" onClick={() => setEditing(true)}>Edit</Button>
          <Button startIcon={<DeleteIcon />} color="error" onClick={() => { if (window.confirm(`Delete ${l.name}? This also removes their follow-ups.`)) remove.mutate(); }}>Delete</Button>
        </>}
      />
      <Box sx={{ display: "grid", gap: 3, gridTemplateColumns: { xs: "1fr", lg: "2fr 3fr" } }}>
        <Paper sx={{ p: 3 }}>
          <TextField select size="small" label="Stage" value={l.status} onChange={(e) => status.mutate(e.target.value as LeadStatus)} sx={{ mb: 3, minWidth: 180 }}>
            {STAGES.map((s) => <MenuItem key={s.key} value={s.key}>{s.label}</MenuItem>)}
          </TextField>
          <Field label="Email">{l.email && <Link href={`mailto:${l.email}`}>{l.email}</Link>}</Field>
          <Field label="Phone">{l.phone && <Link href={`tel:${l.phone}`}>{l.phone}</Link>}</Field>
          <Field label="Source">{l.source}</Field>
          <Field label="Deal value">{l.value != null ? money(l.value) : null}</Field>
          <Field label="Added">{dateOnly(l.createdAt)}</Field>
          <Field label="Notes">{l.notes}</Field>
        </Paper>
        <Paper>
          <Box sx={{ p: 3, pb: 1, display: "flex", justifyContent: "space-between", alignItems: "center" }}>
            <Typography variant="h6">Follow-ups</Typography>
            <Button startIcon={<AddIcon />} onClick={() => setAdding(true)}>Add follow-up</Button>
          </Box>
          <FollowUpList items={fups.data ?? []} showLead={false} empty="No follow-ups yet. Add the next step for this lead." />
        </Paper>
      </Box>
      <LeadFormDialog open={editing} lead={l} onClose={() => setEditing(false)} />
      <FollowUpDialog open={adding} leadId={l.id} onClose={() => setAdding(false)} />
    </>
  );
}
