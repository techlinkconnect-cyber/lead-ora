import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { Box, Button, InputAdornment, MenuItem, Paper, Table, TableBody, TableCell, TableContainer, TableHead, TablePagination, TableRow, TextField, Typography } from "@mui/material";
import SearchIcon from "@mui/icons-material/Search";
import AddIcon from "@mui/icons-material/Add";
import UploadIcon from "@mui/icons-material/UploadFileOutlined";
import { useQuery } from "@tanstack/react-query";
import PageHeader from "../components/PageHeader";
import StatusChip from "../components/StatusChip";
import LeadFormDialog from "../components/LeadFormDialog";
import ImportDialog from "../components/ImportDialog";
import { useAuth } from "../hooks/useAuth";
import { api } from "../services/api";
import { STAGES, dateOnly, money } from "../utils/format";

export default function Leads() {
  const { user } = useAuth();
  const nav = useNavigate();
  const [search, setSearch] = useState("");
  const [q, setQ] = useState("");
  const [status, setStatus] = useState("");
  const [verificationStatus, setVerificationStatus] = useState("");
  const [page, setPage] = useState(0);
  const [size, setSize] = useState(25);
  const [adding, setAdding] = useState(false);
  const [importing, setImporting] = useState(false);

  useEffect(() => { const t = setTimeout(() => { setQ(search); setPage(0); }, 300); return () => clearTimeout(t); }, [search]);

  const { data, isLoading } = useQuery({
    queryKey: ["leads", { q, status, verificationStatus, page, size }],
    queryFn: () => api.leads({
      q: q || undefined, status: status || undefined,
      verificationStatus: verificationStatus ? verificationStatus as "UNVERIFIED" | "VERIFIED" | "NEEDS_REVIEW" : undefined,
      page, size,
    }),
  });

  return (
    <>
      <PageHeader
        title="Leads" subtitle={data ? `${data.total} lead${data.total === 1 ? "" : "s"}` : undefined}
        actions={<>
          <Button startIcon={<UploadIcon />} variant="outlined" onClick={() => setImporting(true)}>Import CSV</Button>
          <Button startIcon={<AddIcon />} variant="contained" onClick={() => setAdding(true)}>Add lead</Button>
        </>}
      />
      <Paper>
        <Box sx={{ p: 2, display: "flex", gap: 2, flexWrap: "wrap" }}>
          <TextField size="small" placeholder="Search name, company, email, phone" value={search} onChange={(e) => setSearch(e.target.value)}
            sx={{ minWidth: 280, flex: 1 }} InputProps={{ startAdornment: <InputAdornment position="start"><SearchIcon fontSize="small" /></InputAdornment> }} />
          <TextField select size="small" label="Stage" value={status} onChange={(e) => { setStatus(e.target.value); setPage(0); }} sx={{ minWidth: 160 }}>
            <MenuItem value="">All stages</MenuItem>
            {STAGES.map((s) => <MenuItem key={s.key} value={s.key}>{s.label}</MenuItem>)}
          </TextField>
          <TextField select size="small" label="Business source" value={verificationStatus}
            onChange={(e) => { setVerificationStatus(e.target.value); setPage(0); }} sx={{ minWidth: 180 }}>
            <MenuItem value="">All verification states</MenuItem>
            <MenuItem value="UNVERIFIED">Unverified</MenuItem>
            <MenuItem value="NEEDS_REVIEW">Needs review</MenuItem>
            <MenuItem value="VERIFIED">Verified</MenuItem>
          </TextField>
        </Box>
        <TableContainer>
          <Table>
            <TableHead>
              <TableRow><TableCell>Lead</TableCell><TableCell>Contact</TableCell><TableCell>Source</TableCell><TableCell>Verification</TableCell><TableCell>Stage</TableCell><TableCell align="right">Value</TableCell><TableCell>Added</TableCell></TableRow>
            </TableHead>
            <TableBody>
              {data?.items.map((l) => (
                <TableRow key={l.id} hover sx={{ cursor: "pointer" }} onClick={() => nav(`/leads/${l.id}`)}>
                  <TableCell><Typography sx={{ fontWeight: 700 }}>{l.name}</Typography><Typography variant="body2" color="text.secondary">{l.company}</Typography></TableCell>
                  <TableCell><Typography variant="body2">{l.email}</Typography><Typography variant="body2" color="text.secondary">{l.phone}</Typography></TableCell>
                  <TableCell>{l.source}</TableCell>
                  <TableCell>{l.verificationStatus}</TableCell>
                  <TableCell><StatusChip status={l.status} /></TableCell>
                  <TableCell align="right">{money(l.value, user?.currency)}</TableCell>
                  <TableCell>{dateOnly(l.createdAt, user?.timeZone)}</TableCell>
                </TableRow>
              ))}
              {!isLoading && !data?.items.length && (
                <TableRow><TableCell colSpan={7} sx={{ py: 6, textAlign: "center" }}>
                  <Typography sx={{ fontWeight: 700 }}>{q || status || verificationStatus ? "No leads match your filters" : "No leads yet"}</Typography>
                  <Typography color="text.secondary">{q || status || verificationStatus ? "Try a different search or stage." : "Add your first lead or import a CSV file."}</Typography>
                </TableCell></TableRow>
              )}
            </TableBody>
          </Table>
        </TableContainer>
        <TablePagination component="div" count={data?.total ?? 0} page={page} rowsPerPage={size} rowsPerPageOptions={[10, 25, 50, 100]}
          onPageChange={(_, p) => setPage(p)} onRowsPerPageChange={(e) => { setSize(Number(e.target.value)); setPage(0); }} />
      </Paper>
      <LeadFormDialog open={adding} onClose={() => setAdding(false)} />
      <ImportDialog open={importing} onClose={() => setImporting(false)} />
    </>
  );
}
