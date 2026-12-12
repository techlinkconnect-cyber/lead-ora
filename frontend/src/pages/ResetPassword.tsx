import { useState } from "react";
import { Link as RouterLink, useNavigate, useSearchParams } from "react-router-dom";
import { Alert, Box, Button, Link, Paper, Stack, TextField, Typography } from "@mui/material";
import { api } from "../services/api";
import { errorMessage } from "../utils/format";

export default function ResetPassword() {
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const token = params.get("token") ?? "";
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  const submit = async (event: React.FormEvent) => {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      await api.confirmPasswordReset(token, password);
      navigate("/login", { replace: true, state: { passwordReset: true } });
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  return (
    <Box sx={{ minHeight: "100%", display: "grid", placeItems: "center", p: 3 }}>
      <Paper component="form" onSubmit={submit} sx={{ p: 4, width: "100%", maxWidth: 420 }}>
        <Stack spacing={2.5}>
          <Typography variant="h5">Choose a new password</Typography>
          {!token && <Alert severity="error">This reset link is incomplete. Request a new one.</Alert>}
          {error && <Alert severity="error">{error}</Alert>}
          <TextField label="New password" type="password" value={password} onChange={(e) => setPassword(e.target.value)}
            helperText="At least 8 characters" required inputProps={{ minLength: 8 }} />
          {token && <Button type="submit" variant="contained" disabled={busy}>Update password</Button>}
          <Link component={RouterLink} to="/forgot-password">Request another reset link</Link>
        </Stack>
      </Paper>
    </Box>
  );
}
