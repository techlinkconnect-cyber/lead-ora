import { useState } from "react";
import { Link as RouterLink } from "react-router-dom";
import { Alert, Box, Button, Link, Paper, Stack, TextField, Typography } from "@mui/material";
import { api } from "../services/api";
import { errorMessage } from "../utils/format";

export default function ForgotPassword() {
  const [email, setEmail] = useState("");
  const [error, setError] = useState("");
  const [sent, setSent] = useState(false);
  const [busy, setBusy] = useState(false);

  const submit = async (event: React.FormEvent) => {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      await api.requestPasswordReset(email);
      setSent(true);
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
          <Typography variant="h5">Reset your password</Typography>
          <Typography color="text.secondary">Enter your account email and we’ll send a reset link if it exists.</Typography>
          {sent && <Alert severity="success">If the account exists, a password reset link will be sent.</Alert>}
          {error && <Alert severity="error">{error}</Alert>}
          {!sent && <>
            <TextField label="Email" type="email" value={email} onChange={(e) => setEmail(e.target.value)} autoFocus required />
            <Button type="submit" variant="contained" disabled={busy}>Send reset link</Button>
          </>}
          <Link component={RouterLink} to="/login">Back to sign in</Link>
        </Stack>
      </Paper>
    </Box>
  );
}
