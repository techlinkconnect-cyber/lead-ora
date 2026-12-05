import { useState } from "react";
import { Link as RouterLink, Navigate, useNavigate } from "react-router-dom";
import { Alert, Box, Button, Link, Paper, Stack, TextField, Typography } from "@mui/material";
import { api } from "../services/api";
import { useAuth } from "../hooks/useAuth";
import { errorMessage } from "../utils/format";

export default function Register() {
  const { user, signIn } = useAuth();
  const nav = useNavigate();
  const [f, setF] = useState({ organizationName: "", name: "", email: "", password: "" });
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  if (user) return <Navigate to="/" replace />;

  const set = (k: keyof typeof f) => (e: React.ChangeEvent<HTMLInputElement>) => setF({ ...f, [k]: e.target.value });

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    setBusy(true); setError("");
    try { signIn(await api.register(f)); nav("/"); }
    catch (err) { setError(errorMessage(err)); }
    finally { setBusy(false); }
  };

  return (
    <Box sx={{ minHeight: "100%", display: "grid", placeItems: "center", p: 3 }}>
      <Paper component="form" onSubmit={submit} sx={{ p: 4, width: "100%", maxWidth: 420 }}>
        <Stack spacing={2.5}>
          <Typography variant="h5">Create your workspace</Typography>
          {error && <Alert severity="error">{error}</Alert>}
          <TextField label="Company name" value={f.organizationName} onChange={set("organizationName")} autoFocus required />
          <TextField label="Your name" value={f.name} onChange={set("name")} required />
          <TextField label="Work email" type="email" value={f.email} onChange={set("email")} required />
          <TextField label="Password" type="password" value={f.password} onChange={set("password")} helperText="At least 8 characters" required inputProps={{ minLength: 8 }} />
          <Button type="submit" variant="contained" size="large" disabled={busy}>Create workspace</Button>
          <Typography color="text.secondary">Already have an account? <Link component={RouterLink} to="/login">Sign in</Link></Typography>
        </Stack>
      </Paper>
    </Box>
  );
}
