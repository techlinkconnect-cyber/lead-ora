import { useEffect, useState } from "react";
import { Link as RouterLink, useNavigate, useParams } from "react-router-dom";
import { Alert, Box, Button, Link, MenuItem, Paper, Stack, TextField, Typography } from "@mui/material";
import EditIcon from "@mui/icons-material/EditOutlined";
import DeleteIcon from "@mui/icons-material/DeleteOutline";
import AddIcon from "@mui/icons-material/Add";
import MessageIcon from "@mui/icons-material/SendOutlined";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import PageHeader from "../components/PageHeader";
import LeadFormDialog from "../components/LeadFormDialog";
import FollowUpDialog from "../components/FollowUpDialog";
import FollowUpList from "../components/FollowUpList";
import MessageDialog from "../components/MessageDialog";
import LoadingIndicator from "../components/LoadingIndicator";
import { useAuth } from "../hooks/useAuth";
import { api, type BusinessVerificationStatus, type LeadStatus } from "../services/api";
import { STAGES, dateOnly, errorMessage, money } from "../utils/format";

function Field({ label, children }: { label: string; children?: React.ReactNode }) {
  return (
    <Box sx={{ mb: 2 }}>
      <Typography color="text.secondary" sx={{ fontSize: 13, fontWeight: 600 }}>{label}</Typography>
      <Typography sx={{ whiteSpace: "pre-wrap" }}>{children || "—"}</Typography>
    </Box>
  );
}

export default function LeadDetail() {
  const { user } = useAuth();
  const { id = "" } = useParams();
  const nav = useNavigate();
  const qc = useQueryClient();
  const [editing, setEditing] = useState(false);
  const [adding, setAdding] = useState(false);
  const [messaging, setMessaging] = useState(false);
  const [verificationNotes, setVerificationNotes] = useState("");

  const lead = useQuery({ queryKey: ["lead", id], queryFn: () => api.lead(id) });
  const fups = useQuery({ queryKey: ["leadFollowups", id], queryFn: () => api.leadFollowUps(id) });
  const score = useQuery({ queryKey: ["leadScore", id], queryFn: () => api.leadScore(id) });
  const status = useMutation({ mutationFn: (s: LeadStatus) => api.setStatus(id, s), onSuccess: () => qc.invalidateQueries() });
  const verification = useMutation({
    mutationFn: (s: BusinessVerificationStatus) => api.setVerification(id, s, verificationNotes),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["lead", id] }),
  });
  const remove = useMutation({ mutationFn: () => api.deleteLead(id), onSuccess: () => { qc.invalidateQueries(); nav("/leads"); } });

  const l = lead.data;
  useEffect(() => { setVerificationNotes(l?.verificationNotes ?? ""); }, [l?.verificationNotes]);
  if (lead.isError) return <Typography>This lead no longer exists. <Link component={RouterLink} to="/leads">Back to leads</Link></Typography>;
  if (!l) return <LoadingIndicator />;

  return (
    <>
      <PageHeader
        title={l.name} subtitle={l.company}
        actions={<>
          <Button startIcon={<MessageIcon />} variant="outlined" onClick={() => setMessaging(true)}>Message</Button>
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
          <Field label="Source URL">{l.sourceUrl && <Link href={l.sourceUrl} target="_blank" rel="noreferrer">{l.sourceUrl}</Link>}</Field>
          <Field label="Business verification">{l.verificationStatus}{l.verifiedAt ? ` · ${dateOnly(l.verifiedAt, user?.timeZone)}` : ""}</Field>
          {l.verificationNotes && <Field label="Verification notes">{l.verificationNotes}</Field>}
          <Stack spacing={1} sx={{ mb: 3 }}>
            <TextField label="Verification notes" size="small" value={verificationNotes} onChange={(e) => setVerificationNotes(e.target.value)} />
            <TextField select size="small" label="Verification status" value={l.verificationStatus}
              onChange={(e) => verification.mutate(e.target.value as BusinessVerificationStatus)}>
              <MenuItem value="UNVERIFIED">Unverified</MenuItem>
              <MenuItem value="NEEDS_REVIEW">Needs review</MenuItem>
              <MenuItem value="VERIFIED">Verified (requires a source URL)</MenuItem>
            </TextField>
            {verification.isError && <Alert severity="error">{errorMessage(verification.error)}</Alert>}
          </Stack>
          <Field label="Deal value">{l.value != null ? money(l.value, user?.currency) : null}</Field>
          <Field label="Added">{dateOnly(l.createdAt, user?.timeZone)}</Field>
          <Field label="Notes">{l.notes}</Field>
        </Paper>
        <Paper>
          <Box sx={{ p: 3, pb: 1, display: "flex", justifyContent: "space-between", alignItems: "center" }}>
            <Typography variant="h6">Follow-ups</Typography>
            <Button startIcon={<AddIcon />} onClick={() => setAdding(true)}>Add follow-up</Button>
          </Box>
          {fups.isLoading ? <LoadingIndicator /> : fups.isError
            ? <Alert severity="error">Could not load follow-ups.</Alert>
            : <FollowUpList items={fups.data ?? []} showLead={false} empty="No follow-ups yet. Add the next step for this lead." />}
        </Paper>
        <Paper sx={{ p: 3 }}>
          <Typography variant="h6" sx={{ mb: 1 }}>Lead priority</Typography>
          {score.isLoading ? <LoadingIndicator /> : score.data ? (
            <>
              <Typography sx={{ fontSize: 28, fontWeight: 800 }}>{score.data.score}/100 · {score.data.category}</Typography>
              <Typography variant="body2" color="text.secondary" sx={{ my: 1 }}>{score.data.explanation}</Typography>
              {score.data.factors.map((factor) => <Typography key={factor} variant="body2">{factor}</Typography>)}
            </>
          ) : <Typography color="text.secondary">Score unavailable.</Typography>}
        </Paper>
      </Box>
      <LeadFormDialog open={editing} lead={l} onClose={() => setEditing(false)} />
      <FollowUpDialog open={adding} leadId={l.id} onClose={() => setAdding(false)} />
      <MessageDialog open={messaging} lead={l} onClose={() => setMessaging(false)} />
    </>
  );
}
