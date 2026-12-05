import { useState } from "react";
import { Alert, Box, Button, MenuItem, Paper, Stack, Table, TableBody, TableCell, TableHead, TableRow, TextField, Typography } from "@mui/material";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import PageHeader from "../components/PageHeader";
import { useAuth } from "../hooks/useAuth";
import { api } from "../services/api";
import { errorMessage } from "../utils/format";

export default function Team() {
  const { user } = useAuth();
  const qc = useQueryClient();
  const team = useQuery({ queryKey: ["team"], queryFn: api.team });
  const [f, setF] = useState({ name: "", email: "", password: "", role: "MEMBER" });
  const [error, setError] = useState("");
  const add = useMutation({
    mutationFn: () => api.addMember(f),
    onSuccess: () => { setF({ name: "", email: "", password: "", role: "MEMBER" }); setError(""); qc.invalidateQueries({ queryKey: ["team"] }); },
    onError: (e) => setError(errorMessage(e)),
  });
  const set = (k: keyof typeof f) => (e: React.ChangeEvent<HTMLInputElement>) => setF({ ...f, [k]: e.target.value });

  return (
    <>
      <PageHeader title="Team" subtitle="People in your workspace" />
      <Box sx={{ display: "grid", gap: 3, gridTemplateColumns: { xs: "1fr", lg: "3fr 2fr" } }}>
        <Paper>
          <Table>
            <TableHead><TableRow><TableCell>Name</TableCell><TableCell>Email</TableCell><TableCell>Role</TableCell></TableRow></TableHead>
            <TableBody>
              {team.data?.map((m) => (
                <TableRow key={m.id}><TableCell sx={{ fontWeight: 700 }}>{m.name}</TableCell><TableCell>{m.email}</TableCell><TableCell>{m.role === "ADMIN" ? "Admin" : "Member"}</TableCell></TableRow>
              ))}
            </TableBody>
          </Table>
        </Paper>
        {user?.role === "ADMIN" && (
          <Paper sx={{ p: 3 }} component="form" onSubmit={(e: React.FormEvent) => { e.preventDefault(); add.mutate(); }}>
            <Stack spacing={2}>
              <Typography variant="h6">Add a teammate</Typography>
              {error && <Alert severity="error">{error}</Alert>}
              <TextField label="Name" value={f.name} onChange={set("name")} required />
              <TextField label="Email" type="email" value={f.email} onChange={set("email")} required />
              <TextField label="Temporary password" type="password" value={f.password} onChange={set("password")} helperText="At least 8 characters" required inputProps={{ minLength: 8 }} />
              <TextField select label="Role" value={f.role} onChange={set("role")}>
                <MenuItem value="MEMBER">Member</MenuItem><MenuItem value="ADMIN">Admin</MenuItem>
              </TextField>
              <Button type="submit" variant="contained" disabled={add.isPending}>Add teammate</Button>
            </Stack>
          </Paper>
        )}
      </Box>
    </>
  );
}
