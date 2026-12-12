import { useState } from "react";
import { Alert, Button, Dialog, DialogActions, DialogContent, DialogTitle, Link, Stack, Typography } from "@mui/material";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { api, type ImportResult } from "../services/api";
import { errorMessage } from "../utils/format";

const TEMPLATE = "name,company,email,phone,source,source_url,value,status,notes\nAsha Rao,Rao Textiles,asha@example.com,+91 98765 43210,Referral,https://example.com/business-profile,150000,NEW,Met at trade fair\n";

export default function ImportDialog({ open, onClose }: { open: boolean; onClose: () => void }) {
  const qc = useQueryClient();
  const [file, setFile] = useState<File | null>(null);
  const [result, setResult] = useState<ImportResult | null>(null);
  const [error, setError] = useState("");

  const run = useMutation({
    mutationFn: () => api.importLeads(file!),
    onSuccess: (r) => { setResult(r); setError(""); qc.invalidateQueries(); },
    onError: (e) => setError(errorMessage(e)),
  });

  const close = () => { setFile(null); setResult(null); setError(""); onClose(); };
  const templateUrl = "data:text/csv;charset=utf-8," + encodeURIComponent(TEMPLATE);

  return (
    <Dialog open={open} onClose={close}>
      <DialogTitle sx={{ fontWeight: 800 }}>Import leads from CSV</DialogTitle>
      <DialogContent>
        <Stack spacing={2} sx={{ pt: 1 }}>
          <Typography color="text.secondary">
            Your file needs a <b>name</b> column. Optional columns: company, email, phone, source, source_url, value, status, notes.
            Only import data you are authorized to use. Imported records remain unverified until reviewed and verified by a team member.{" "}
            <Link href={templateUrl} download="leadora-import-template.csv">Download a template</Link>
          </Typography>
          <Button variant="outlined" component="label">
            {file ? file.name : "Choose CSV file"}
            <input hidden type="file" accept=".csv,text/csv" onChange={(e) => { setFile(e.target.files?.[0] ?? null); setResult(null); }} />
          </Button>
          {error && <Alert severity="error">{error}</Alert>}
          {result && (
            <Alert severity={result.skipped ? "warning" : "success"}>
              Imported {result.imported} lead{result.imported === 1 ? "" : "s"}{result.skipped ? `, skipped ${result.skipped}` : ""}.
              {result.errors.map((m) => <div key={m}>{m}</div>)}
            </Alert>
          )}
        </Stack>
      </DialogContent>
      <DialogActions sx={{ px: 3, pb: 2 }}>
        <Button onClick={close}>{result ? "Done" : "Cancel"}</Button>
        <Button variant="contained" disabled={!file || run.isPending} onClick={() => run.mutate()}>Import leads</Button>
      </DialogActions>
    </Dialog>
  );
}
