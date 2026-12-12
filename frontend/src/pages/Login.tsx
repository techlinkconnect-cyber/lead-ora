import { useState } from "react";
import { Link as RouterLink, Navigate, useLocation, useNavigate } from "react-router-dom";
import { Alert, Box, Button, Link, Paper, Stack, TextField, Typography } from "@mui/material";
import { api } from "../services/api";
import { useAuth } from "../hooks/useAuth";
import { errorMessage } from "../utils/format";
import { INK } from "../theme";

export default function Login() {
  const { user, signIn } = useAuth();
  const nav = useNavigate();
  const location = useLocation();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  if (user) return <Navigate to="/" replace />;

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    setBusy(true); setError("");
    try { signIn(await api.login({ email, password })); nav("/"); }
    catch (err) { setError(errorMessage(err)); }
    finally { setBusy(false); }
  };

  return (
    <Box sx={{ minHeight: "100%", display: "grid", gridTemplateColumns: { xs: "1fr", md: "1fr 1fr" } }}>
      <Box sx={{ bgcolor: INK, color: "#fff", p: 6, display: { xs: "none", md: "flex" }, flexDirection: "column", justifyContent: "space-between" }}>
        <Typography sx={{ fontWeight: 800, fontSize: 26, letterSpacing: "-0.03em" }}>Lead<span style={{ color: "#3DD6B5" }}>Ora</span></Typography>
        <Box>
          <Typography sx={{ fontSize: 40, fontWeight: 800, lineHeight: 1.1, letterSpacing: "-0.03em", maxWidth: 440 }}>
            Every lead gets a next step.
          </Typography>
          <Typography sx={{ color: "#8FA6AD", mt: 2, maxWidth: 420 }}>
            Capture leads, move them through your pipeline, and never miss a follow-up.
          </Typography>
        </Box>
        <Typography variant="caption" sx={{ color: "#8FA6AD" }}>Lead generation and management for growing sales teams</Typography>
      </Box>
      <Box sx={{ display: "grid", placeItems: "center", p: 3 }}>
        <Paper component="form" onSubmit={submit} sx={{ p: 4, width: "100%", maxWidth: 400 }}>
          <Stack spacing={2.5}>
            <Typography variant="h5">Sign in</Typography>
            {location.state?.passwordReset && <Alert severity="success">Password updated. Sign in with your new password.</Alert>}
            {error && <Alert severity="error">{error}</Alert>}
            <TextField label="Email" type="email" value={email} onChange={(e) => setEmail(e.target.value)} autoFocus required />
            <TextField label="Password" type="password" value={password} onChange={(e) => setPassword(e.target.value)} required />
            <Button type="submit" variant="contained" size="large" disabled={busy}>Sign in</Button>
            <Link component={RouterLink} to="/forgot-password" underline="hover" sx={{ alignSelf: "flex-end", fontSize: 14 }}>
              Forgot password?
            </Link>
            <Typography color="text.secondary">New to LeadOra? <Link component={RouterLink} to="/register">Create an account</Link></Typography>
          </Stack>
        </Paper>
      </Box>
    </Box>
  );
}
