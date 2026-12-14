import { useState } from "react";
import { Accordion, AccordionDetails, AccordionSummary, Alert, Box, Button, Chip, CircularProgress, Paper, Stack, TextField, Typography } from "@mui/material";
import EmailIcon from "@mui/icons-material/EmailOutlined";
import ExpandMoreIcon from "@mui/icons-material/ExpandMore";
import HelpOutlineIcon from "@mui/icons-material/HelpOutline";
import PageHeader from "../components/PageHeader";
import { api } from "../services/api";
import { errorMessage } from "../utils/format";

const faqs = [
  {
    question: "How do I add or import leads?",
    answer: "Open Leads and select Add lead, or choose Import CSV to upload a file. You can download a template from the import dialog and import up to 2,000 leads at a time.",
  },
  {
    question: "How do I move a lead through the pipeline?",
    answer: "Open Pipeline and drag a lead to another stage, or open the lead and change its stage there.",
  },
  {
    question: "Do follow-ups send messages automatically?",
    answer: "No. Due follow-ups create in-app reminders. Email and WhatsApp messages are sent only when you choose to send them.",
  },
  {
    question: "What do I need to send a lead a message?",
    answer: "The lead must have a contact address, and the email or WhatsApp provider must be configured. Obtain any consent required by your provider and applicable law before messaging.",
  },
  {
    question: "How do I add team members?",
    answer: "An admin can open Team, enter a teammate's details and temporary password, and choose their role. Each company has its own workspace.",
  },
  {
    question: "How do I change my currency or time zone?",
    answer: "Open Settings and save your preferred currency and time zone. Values are displayed in your selected currency without conversion, and the time zone determines the dashboard's due-today count.",
  },
  {
    question: "How do I reset my password?",
    answer: "Select Forgot password? on the sign-in page and enter your account email. If password-reset email is configured, a reset link will be sent and remains valid for 30 minutes.",
  },
];

export default function Support() {
  const [subject, setSubject] = useState("");
  const [message, setMessage] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [sent, setSent] = useState(false);

  const submit = async (event: React.FormEvent) => {
    event.preventDefault();
    setBusy(true);
    setError("");
    setSent(false);
    try {
      await api.sendSupportRequest({ subject: subject.trim(), message: message.trim() });
      setSubject("");
      setMessage("");
      setSent(true);
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  return (
    <>
      <PageHeader title="Support" subtitle="Find answers or tell us about an issue" />
      <Box sx={{ display: "grid", gap: 3, gridTemplateColumns: { xs: "1fr", lg: "minmax(0, 1fr) minmax(0, 1.2fr)" }, maxWidth: 1200, alignItems: "start" }}>
        <Paper component="form" onSubmit={submit} sx={{ p: 3 }}>
          <Stack spacing={2.5}>
            <Box>
              <Typography variant="h6">Get in touch</Typography>
              <Typography variant="body2" color="text.secondary">Share the details and we'll help you find a solution.</Typography>
            </Box>
            <TextField required label="Subject" value={subject} onChange={(event) => setSubject(event.target.value)} inputProps={{ maxLength: 150 }} />
            <TextField label="Describe the issue" value={message} onChange={(event) => setMessage(event.target.value)}
              required multiline minRows={5} inputProps={{ maxLength: 3000 }} />
            <Typography variant="body2" color="text.secondary">
              Your name, email and company will be included so we can respond.
            </Typography>
            {error && <Alert severity="error">{error}</Alert>}
            {sent && <Alert severity="success">Your support request was sent.</Alert>}
            <Button type="submit" variant="contained" startIcon={busy ? <CircularProgress size={18} /> : <EmailIcon />}
              disabled={busy || !subject.trim() || !message.trim()} sx={{ alignSelf: "flex-start" }}>
              Send
            </Button>
          </Stack>
        </Paper>
        <Paper sx={{ p: { xs: 2, sm: 3 }, background: "linear-gradient(145deg, #ffffff 35%, #f0faf7 100%)" }}>
          <Stack direction="row" spacing={1.5} alignItems="center" sx={{ mb: 2 }}>
            <Box sx={{ display: "grid", placeItems: "center", p: 1, borderRadius: 2, bgcolor: "rgba(14,143,126,.1)", color: "primary.main" }}>
              <HelpOutlineIcon />
            </Box>
            <Box sx={{ flex: 1 }}>
              <Typography variant="h6">Frequently asked questions</Typography>
              <Typography variant="body2" color="text.secondary">Quick answers to help you get started.</Typography>
            </Box>
            <Chip label={`${faqs.length} answers`} size="small" sx={{ display: { xs: "none", sm: "inline-flex" } }} />
          </Stack>
          <Stack spacing={1}>
            {faqs.map((faq, index) => (
              <Accordion key={faq.question} disableGutters elevation={0} defaultExpanded={index === 0}
                sx={{ border: "1px solid", borderColor: "divider", borderRadius: "8px !important", overflow: "hidden", "&:before": { display: "none" } }}>
                <AccordionSummary expandIcon={<ExpandMoreIcon />} aria-controls={`faq-answer-${index}`} id={`faq-question-${index}`}>
                  <Typography sx={{ fontWeight: 700, fontSize: 14 }}>{faq.question}</Typography>
                </AccordionSummary>
                <AccordionDetails sx={{ pt: 0 }}>
                  <Typography variant="body2" color="text.secondary">{faq.answer}</Typography>
                </AccordionDetails>
              </Accordion>
            ))}
          </Stack>
        </Paper>
      </Box>
    </>
  );
}
