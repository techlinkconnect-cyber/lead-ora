import { useState } from "react";
import { Navigate } from "react-router-dom";
import { Alert, Paper, Table, TableBody, TableCell, TableContainer, TableHead, TablePagination, TableRow, Typography } from "@mui/material";
import { useQuery } from "@tanstack/react-query";
import LoadingIndicator from "../components/LoadingIndicator";
import PageHeader from "../components/PageHeader";
import { useAuth } from "../hooks/useAuth";
import { api } from "../services/api";

export default function PlatformAdmins() {
  const { platformAdmin } = useAuth();
  const [page, setPage] = useState(0);
  const [size, setSize] = useState(25);
  const admins = useQuery({
    queryKey: ["platformAdmins", page, size],
    queryFn: () => api.platformAdmins(page, size),
    enabled: platformAdmin,
  });

  if (!platformAdmin) return <Navigate to="/" replace />;

  return (
    <>
      <PageHeader title="All admins" subtitle="Administrators across company workspaces" />
      <Paper>
        {admins.isError && <Alert severity="error">Could not load administrators. Please try again.</Alert>}
        {admins.isLoading && <LoadingIndicator />}
        <TableContainer>
          <Table>
            <TableHead><TableRow><TableCell>Name</TableCell><TableCell>Email</TableCell><TableCell>Company</TableCell><TableCell>Role</TableCell></TableRow></TableHead>
            <TableBody>
              {admins.data?.items.map((admin) => (
                <TableRow key={admin.email}>
                  <TableCell>{admin.name}</TableCell><TableCell>{admin.email}</TableCell>
                  <TableCell>{admin.company}</TableCell><TableCell>Admin</TableCell>
                </TableRow>
              ))}
              {admins.data && admins.data.total === 0 && (
                <TableRow><TableCell colSpan={4}><Typography color="text.secondary">No administrators found.</Typography></TableCell></TableRow>
              )}
            </TableBody>
          </Table>
        </TableContainer>
        {admins.data && <TablePagination component="div" count={admins.data.total}
          page={Math.min(page, Math.max(0, Math.ceil(admins.data.total / size) - 1))}
          rowsPerPage={size} rowsPerPageOptions={[10, 25, 50, 100]}
          onPageChange={(_, nextPage) => setPage(nextPage)}
          onRowsPerPageChange={(e) => { setSize(Number(e.target.value)); setPage(0); }} />}
      </Paper>
    </>
  );
}
