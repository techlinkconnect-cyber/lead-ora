import { Box, Checkbox, IconButton, List, ListItem, ListItemText, Typography } from "@mui/material";
import DeleteIcon from "@mui/icons-material/DeleteOutline";
import { Link as RouterLink } from "react-router-dom";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { api, type FollowUp } from "../services/api";
import { dateTime } from "../utils/format";
import { SIGNAL } from "../theme";
import { useAuth } from "../hooks/useAuth";

export default function FollowUpList({ items, showLead = true, empty }: { items: FollowUp[]; showLead?: boolean; empty: string }) {
  const { user } = useAuth();
  const qc = useQueryClient();
  const toggle = useMutation({
    mutationFn: (f: FollowUp) => (f.completed ? api.reopenFollowUp(f.id) : api.completeFollowUp(f.id)),
    onSuccess: () => qc.invalidateQueries(),
  });
  const remove = useMutation({ mutationFn: (id: string) => api.deleteFollowUp(id), onSuccess: () => qc.invalidateQueries() });

  if (!items.length) return <Typography color="text.secondary" sx={{ p: 3 }}>{empty}</Typography>;

  return (
    <List disablePadding>
      {items.map((f) => {
        const overdue = !f.completed && new Date(f.dueAt) < new Date();
        return (
          <ListItem key={f.id} divider secondaryAction={
            <IconButton edge="end" aria-label="Delete follow-up" onClick={() => remove.mutate(f.id)}><DeleteIcon fontSize="small" /></IconButton>
          }>
            <Checkbox checked={f.completed} onChange={() => toggle.mutate(f)} inputProps={{ "aria-label": `Mark "${f.title}" ${f.completed ? "pending" : "done"}` }} />
            <ListItemText
              primary={<span style={{ textDecoration: f.completed ? "line-through" : "none", fontWeight: 600 }}>{f.title}</span>}
              secondary={
                <Box component="span" sx={{ color: overdue ? SIGNAL : "text.secondary", fontWeight: overdue ? 700 : 400 }}>
                  {overdue ? "Overdue · " : ""}{dateTime(f.dueAt, user?.timeZone)}
                  {showLead && <> · <RouterLink to={`/leads/${f.leadId}`} style={{ color: "inherit" }}>{f.leadName}</RouterLink></>}
                </Box>
              }
            />
          </ListItem>
        );
      })}
    </List>
  );
}
