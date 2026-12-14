import { Alert, Box, Button, Paper, Stack, Typography } from "@mui/material";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useNavigate } from "react-router-dom";
import PageHeader from "../components/PageHeader";
import LoadingIndicator from "../components/LoadingIndicator";
import { api } from "../services/api";
import { dateTime } from "../utils/format";
import { useAuth } from "../hooks/useAuth";

export default function Notifications() {
  const { user } = useAuth();
  const nav = useNavigate();
  const qc = useQueryClient();
  const query = useQuery({ queryKey: ["notifications"], queryFn: api.notifications, refetchInterval: 30000 });
  const markRead = useMutation({
    mutationFn: api.markNotificationRead,
    onSuccess: () => qc.invalidateQueries({ queryKey: ["notifications"] }),
  });
  const unread = (query.data ?? []).filter((item) => !item.readAt);

  return (
    <>
      <PageHeader title="Notifications" subtitle={`${unread.length} unread in-app reminder${unread.length === 1 ? "" : "s"}`} />
      {markRead.isError && <Alert severity="error" sx={{ mb: 2 }}>Could not mark the reminder as read. Please try again.</Alert>}
      <Paper>
        {query.isLoading ? <LoadingIndicator /> : query.isError && !query.data ? <Alert severity="error">Could not load notifications.</Alert> : !query.data?.length ? (
          <Typography color="text.secondary" sx={{ p: 3 }}>Due follow-ups will appear here as in-app reminders. No email or WhatsApp messages are sent automatically.</Typography>
        ) : (
          <Stack divider={<Box sx={{ borderBottom: 1, borderColor: "divider" }} />}>
            {query.data.map((item) => (
              <Box key={item.id} sx={{ p: 2.5, display: "flex", gap: 2, alignItems: "center", bgcolor: item.readAt ? "background.paper" : "rgba(14,143,126,.05)" }}>
                <Box sx={{ flex: 1 }}>
                  <Typography sx={{ fontWeight: item.readAt ? 500 : 700 }}>{item.title}</Typography>
                  <Typography variant="body2" color="text.secondary">{dateTime(item.createdAt, user?.timeZone)}</Typography>
                </Box>
                <Button onClick={() => nav("/follow-ups")}>View follow-ups</Button>
                {!item.readAt && <Button disabled={markRead.isPending} onClick={() => markRead.mutate(item.id)}>Mark read</Button>}
              </Box>
            ))}
          </Stack>
        )}
      </Paper>
    </>
  );
}
