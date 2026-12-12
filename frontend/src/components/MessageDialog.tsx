import { useState } from "react";
import { Alert, Button, Dialog, DialogActions, DialogContent, DialogTitle, MenuItem, Stack, TextField, Typography } from "@mui/material";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api, type Lead } from "../services/api";
import { dateTime, errorMessage } from "../utils/format";
import { useAuth } from "../hooks/useAuth";

export default function MessageDialog({ open, lead, onClose }: { open: boolean; lead: Lead; onClose: () => void }) {
  const { user } = useAuth();
  const [channel, setChannel] = useState<"EMAIL" | "WHATSAPP">("EMAIL");
  const [message, setMessage] = useState("");
  const [templateName, setTemplateName] = useState("");
  const [error, setError] = useState("");
  const qc = useQueryClient();
  const config = useQuery({ queryKey: ["messagingConfig"], queryFn: api.messagingConfig, enabled: open });
  const history = useQuery({ queryKey: ["messages", lead.id], queryFn: () => api.messageHistory(lead.id), enabled: open });
  const send = useMutation({
    mutationFn: () => api.sendMessage(lead.id, { channel, message, templateName: channel === "WHATSAPP" ? templateName : undefined }),
    onSuccess: (result) => {
      setError(result.status === "FAILED" ? `Message not sent (${result.errorCode ?? "delivery failed"}). Check provider configuration and try again.` : "");
      setMessage("");
      qc.invalidateQueries({ queryKey: ["messages", lead.id] });
    },
    onError: (e) => setError(errorMessage(e)),
  });

  const configured = channel === "EMAIL" ? config.data?.emailConfigured : config.data?.whatsappConfigured;
  const consent = channel === "EMAIL" ? lead.emailOptIn : lead.whatsappOptIn;
  const hasRecipient = channel === "EMAIL" ? !!lead.email : !!lead.phone;
  const historyItems = history.data ?? [];

  return (
    <Dialog open={open} onClose={onClose}>
      <DialogTitle sx={{ fontWeight: 800 }}>Send a message to {lead.name}</DialogTitle>
      <DialogContent>
        <Stack spacing={2} sx={{ pt: 1 }}>
          <Alert severity="info">Messages are sent only when you press Send. Automated follow-ups do not send email or WhatsApp messages.</Alert>
          <TextField select label="Channel" value={channel} onChange={(e) => setChannel(e.target.value as "EMAIL" | "WHATSAPP")}>
            <MenuItem value="EMAIL">Email</MenuItem>
            <MenuItem value="WHATSAPP">WhatsApp</MenuItem>
          </TextField>
          <Alert severity={consent ? "success" : "warning"}>
            {consent ? "Consent is confirmed for this channel." : "This lead has no confirmed consent for this channel. Update the lead only after consent is obtained."}
          </Alert>
          {!configured && <Alert severity="warning">This provider is not configured. Set its environment variables and restart the backend.</Alert>}
          {!hasRecipient && <Alert severity="warning">Add a {channel === "EMAIL" ? "valid email address" : "phone number"} to this lead first.</Alert>}
          {channel === "WHATSAPP" && <TextField required label="Approved WhatsApp template name" value={templateName} onChange={(e) => setTemplateName(e.target.value)} />}
          <TextField required label={channel === "WHATSAPP" ? "Template body variable" : "Message"} multiline minRows={4} value={message} onChange={(e) => setMessage(e.target.value)} inputProps={{ maxLength: 5000 }} />
          {error && <Alert severity="error">{error}</Alert>}
          {historyItems.length > 0 && (
            <Stack spacing={1}>
              <Typography variant="subtitle2">Recent delivery attempts</Typography>
              {historyItems.map((item) => (
                <Typography key={item.id} variant="body2" color={item.status === "FAILED" ? "error" : "text.secondary"}>
                  {item.channel} · {item.status} · {dateTime(item.createdAt, user?.timeZone)}{item.errorCode ? ` · ${item.errorCode}` : ""}
                </Typography>
              ))}
            </Stack>
          )}
        </Stack>
      </DialogContent>
      <DialogActions sx={{ px: 3, pb: 2 }}>
        <Button onClick={onClose}>Close</Button>
        <Button variant="contained" disabled={!consent || !configured || !hasRecipient || !message.trim() || (channel === "WHATSAPP" && !templateName.trim()) || send.isPending}
          onClick={() => { setError(""); send.mutate(); }}>
          Send {channel === "EMAIL" ? "email" : "WhatsApp"}
        </Button>
      </DialogActions>
    </Dialog>
  );
}
