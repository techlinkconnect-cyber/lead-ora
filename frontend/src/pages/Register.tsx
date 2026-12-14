import { useEffect, useState } from "react";
import { Link as RouterLink, Navigate, useNavigate } from "react-router-dom";
import { Alert, Autocomplete, Box, Button, Link, Paper, Stack, TextField, Typography } from "@mui/material";
import { api } from "../services/api";
import { useAuth } from "../hooks/useAuth";
import { errorMessage } from "../utils/format";
import { currencies, timeZones } from "../utils/regions";

export default function Register() {
  const { user, signIn } = useAuth();
  const nav = useNavigate();
  const [f, setF] = useState({ organizationName: "", name: "", email: "", password: "" });
  const [currency, setCurrency] = useState<string | null>(null);
  const [timeZone, setTimeZone] = useState<string | null>(() => Intl.DateTimeFormat().resolvedOptions().timeZone || null);
  const [suggestionError, setSuggestionError] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    let active = true;
    let region: string | undefined;
    try {
      region = new Intl.Locale(navigator.language).maximize().region;
    } catch (e) {
      if (!(e instanceof RangeError)) throw e;
    }
    if (!region) {
      setSuggestionError("Could not detect your browser region. Please select a currency.");
    } else {
      api.regionCurrency(region)
        .then((result) => { if (active) setCurrency((current) => current ?? result.currency); })
        .catch(() => { if (active) setSuggestionError("Could not suggest a currency for your browser region. Please select one."); });
    }
    return () => { active = false; };
  }, []);

  if (user) return <Navigate to="/" replace />;

  const set = (k: keyof typeof f) => (e: React.ChangeEvent<HTMLInputElement>) => setF({ ...f, [k]: e.target.value });
  const zoneOptions = timeZone && !timeZones.some((zone) => zone.value === timeZone)
    ? [{ value: timeZone, label: `${timeZone} (detected)` }, ...timeZones] : timeZones;
  const currencyOptions = currency && !currencies.includes(currency) ? [currency, ...currencies] : currencies;

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!currency || !timeZone) {
      setError("Select a currency and time zone.");
      return;
    }
    setBusy(true); setError("");
    try { signIn(await api.register({ ...f, currency, timeZone })); nav("/"); }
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
          {suggestionError && <Alert severity="warning">{suggestionError}</Alert>}
          <Autocomplete
            options={currencyOptions}
            value={currency}
            onChange={(_, value) => setCurrency(value)}
            renderInput={(params) => <TextField {...params} label="Currency" required
              helperText="Suggested from your browser region; you can change it." />}
          />
          <Autocomplete
            options={zoneOptions.map((zone) => zone.value)}
            value={timeZone}
            getOptionLabel={(value) => zoneOptions.find((zone) => zone.value === value)?.label ?? value}
            onChange={(_, value) => setTimeZone(value)}
            renderInput={(params) => <TextField {...params} label="Time zone" required
              helperText="Detected from your device; you can change it." />}
          />
          <Button type="submit" variant="contained" size="large" disabled={busy}>Create workspace</Button>
          <Typography color="text.secondary">Already have an account? <Link component={RouterLink} to="/login">Sign in</Link></Typography>
        </Stack>
      </Paper>
    </Box>
  );
}
