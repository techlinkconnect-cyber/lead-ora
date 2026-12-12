import { useState } from "react";
import { Alert, Autocomplete, Button, Paper, Stack, TextField, Typography } from "@mui/material";
import { useQueryClient } from "@tanstack/react-query";
import PageHeader from "../components/PageHeader";
import { useAuth } from "../hooks/useAuth";
import { api } from "../services/api";
import { errorMessage } from "../utils/format";

const currencies = Intl.supportedValuesOf("currency");
const timeZones = Array.from(new Set(["UTC", ...Intl.supportedValuesOf("timeZone")])).sort();

export default function Settings() {
  const { user, updateUser } = useAuth();
  const queryClient = useQueryClient();
  const [currency, setCurrency] = useState(user?.currency ?? "INR");
  const [timeZone, setTimeZone] = useState(user?.timeZone ?? "Asia/Kolkata");
  const [error, setError] = useState("");
  const [saved, setSaved] = useState(false);
  const [busy, setBusy] = useState(false);

  const save = async (event: React.FormEvent) => {
    event.preventDefault();
    setBusy(true);
    setError("");
    setSaved(false);
    try {
      const updated = await api.updatePreferences({ currency, timeZone });
      updateUser(updated);
      queryClient.invalidateQueries();
      setSaved(true);
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  return (
    <>
      <PageHeader title="Settings" subtitle="Choose how dates and deal values are displayed for your account" />
      <Paper component="form" onSubmit={save} sx={{ p: 3, maxWidth: 620 }}>
        <Stack spacing={2.5}>
          <Typography variant="h6">Regional preferences</Typography>
          <Autocomplete
            options={currencies}
            value={currency}
            onChange={(_, value) => value && setCurrency(value)}
            renderInput={(params) => <TextField {...params} label="Currency" helperText="All supported ISO currencies" />}
          />
          <Autocomplete
            options={timeZones}
            value={timeZone}
            onChange={(_, value) => value && setTimeZone(value)}
            renderInput={(params) => <TextField {...params} label="Time zone" helperText="Used for dates, reminders, and the dashboard’s due-today count" />}
          />
          {error && <Alert severity="error">{error}</Alert>}
          {saved && <Alert severity="success">Preferences saved.</Alert>}
          <Button type="submit" variant="contained" disabled={busy || !user}>Save preferences</Button>
        </Stack>
      </Paper>
    </>
  );
}
