import { useState } from "react";
import { Alert, Box, Button, Dialog, DialogActions, DialogContent, DialogTitle, MenuItem, Paper, Stack, Table, TableBody, TableCell, TableHead, TableRow, TextField, Typography } from "@mui/material";
import EditIcon from "@mui/icons-material/EditOutlined";
import DeleteIcon from "@mui/icons-material/DeleteOutline";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import PageHeader from "../components/PageHeader";
import LoadingIndicator from "../components/LoadingIndicator";
import { useAuth } from "../hooks/useAuth";
import { api } from "../services/api";
import { errorMessage } from "../utils/format";

export default function Team() {
  const { user, organization, updateOrganization } = useAuth();
  const qc = useQueryClient();
  const team = useQuery({ queryKey: ["team"], queryFn: api.team });
  const [f, setF] = useState({ name: "", email: "", password: "", role: "MEMBER" });
  const [editing, setEditing] = useState<{ id: string; name: string; email: string; role: string } | null>(null);
  const [companyName, setCompanyName] = useState<string | null>(null);
  const [companyError, setCompanyError] = useState("");
  const [error, setError] = useState("");
  const [memberError, setMemberError] = useState("");
  const [editError, setEditError] = useState("");
  const add = useMutation({
    mutationFn: () => api.addMember(f),
    onSuccess: () => { setF({ name: "", email: "", password: "", role: "MEMBER" }); setError(""); qc.invalidateQueries({ queryKey: ["team"] }); },
    onError: (e) => setError(errorMessage(e)),
  });
  const update = useMutation({
    mutationFn: () => editing
      ? api.updateMember(editing.id, { name: editing.name, email: editing.email, role: editing.role })
      : Promise.reject(new Error("No member selected")),
    onSuccess: () => { setEditing(null); setEditError(""); qc.invalidateQueries({ queryKey: ["team"] }); },
    onError: (e) => setEditError(errorMessage(e)),
  });
  const remove = useMutation({
    mutationFn: api.deleteMember,
    onSuccess: () => { setMemberError(""); qc.invalidateQueries({ queryKey: ["team"] }); },
    onError: (e) => setMemberError(errorMessage(e)),
  });
  const updateCompany = useMutation({
    mutationFn: (name: string) => api.updateOrganization(name),
    onSuccess: (result) => { updateOrganization(result.name); setCompanyName(null); setCompanyError(""); },
    onError: (e) => setCompanyError(errorMessage(e)),
  });
  const set = (k: keyof typeof f) => (e: React.ChangeEvent<HTMLInputElement>) => setF({ ...f, [k]: e.target.value });
  const setEditField = (k: "name" | "email" | "role") => (e: React.ChangeEvent<HTMLInputElement>) =>
    setEditing((current) => current ? { ...current, [k]: e.target.value } : current);

  return (
    <>
      <PageHeader title="Team" subtitle={user?.role === "ADMIN" && organization
        ? `People in your workspace | Company: ${organization}`
        : "People in your workspace"} actions={user?.role === "ADMIN"
          ? <Button startIcon={<EditIcon />} onClick={() => { setCompanyError(""); setCompanyName(organization); }}>Modify company name</Button>
          : undefined} />
      {team.isError && <Alert severity="error" sx={{ mb: 2 }}>Could not load team members.</Alert>}
      {memberError && <Alert severity="error" sx={{ mb: 2 }}>{memberError}</Alert>}
      <Box sx={{ display: "grid", gap: 3, gridTemplateColumns: { xs: "1fr", lg: "3fr 2fr" } }}>
        <Paper>
          {team.isLoading && <LoadingIndicator />}
          <Table>
            <TableHead><TableRow><TableCell>Name</TableCell><TableCell>Email</TableCell><TableCell>Role</TableCell>{user?.role === "ADMIN" && <TableCell align="right">Actions</TableCell>}</TableRow></TableHead>
            <TableBody>
              {team.data?.map((m) => (
                <TableRow key={m.id}>
                  <TableCell sx={{ fontWeight: 700 }}>{m.name}</TableCell>
                  <TableCell>{m.email}</TableCell>
                  <TableCell>{m.role === "ADMIN" ? "Admin" : "Member"}</TableCell>
                  {user?.role === "ADMIN" && <TableCell align="right" sx={{ whiteSpace: "nowrap" }}>
                    <Button size="small" startIcon={<EditIcon />} onClick={() => {
                      setEditError("");
                      setEditing({ id: m.id, name: m.name, email: m.email, role: m.role });
                    }}>Modify</Button>
                    <Button size="small" color="error" startIcon={<DeleteIcon />} disabled={m.id === user.id || remove.isPending}
                      onClick={() => {
                        if (window.confirm(`Delete ${m.name} (${m.email}) from this workspace?`)) {
                          setMemberError("");
                          remove.mutate(m.id);
                        }
                      }}>Delete</Button>
                  </TableCell>}
                </TableRow>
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
      <Dialog open={companyName !== null} onClose={() => !updateCompany.isPending && setCompanyName(null)} fullWidth maxWidth="xs">
        <Box component="form" onSubmit={(e: React.FormEvent) => {
          e.preventDefault();
          if (companyName?.trim() && !updateCompany.isPending) updateCompany.mutate(companyName.trim());
        }}>
          <DialogTitle>Modify company name</DialogTitle>
          <DialogContent>
            <Stack spacing={2} sx={{ pt: 1 }}>
              {companyError && <Alert severity="error">{companyError}</Alert>}
              <TextField label="Company name" value={companyName ?? ""} onChange={(e) => setCompanyName(e.target.value)}
                required fullWidth autoFocus inputProps={{ maxLength: 200 }} />
            </Stack>
          </DialogContent>
          <DialogActions sx={{ px: 3, pb: 2 }}>
            <Button disabled={updateCompany.isPending} onClick={() => setCompanyName(null)}>Cancel</Button>
            <Button type="submit" variant="contained" disabled={!companyName?.trim() || updateCompany.isPending}>Save</Button>
          </DialogActions>
        </Box>
      </Dialog>
      <Dialog open={!!editing} onClose={() => setEditing(null)} fullWidth maxWidth="xs">
        <DialogTitle>Modify team member</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ pt: 1 }}>
            {editError && <Alert severity="error">{editError}</Alert>}
            <TextField label="Name" value={editing?.name ?? ""} onChange={setEditField("name")} required />
            <TextField label="Email" type="email" value={editing?.email ?? ""} onChange={setEditField("email")} required />
            <TextField select label="Role" value={editing?.role ?? "MEMBER"} onChange={setEditField("role")}
              disabled={editing?.id === user?.id}>
              <MenuItem value="MEMBER">Member</MenuItem><MenuItem value="ADMIN">Admin</MenuItem>
            </TextField>
            {editing?.id === user?.id && <Typography variant="caption" color="text.secondary">You cannot change your own role.</Typography>}
          </Stack>
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setEditing(null)}>Cancel</Button>
          <Button variant="contained" disabled={!editing?.name.trim() || !editing?.email.trim() || update.isPending}
            onClick={() => update.mutate()}>Save</Button>
        </DialogActions>
      </Dialog>
    </>
  );
}
