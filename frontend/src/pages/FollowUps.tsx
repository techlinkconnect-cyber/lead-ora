import { useState } from "react";
import { Alert, Button, Paper, Tab, Tabs } from "@mui/material";
import AddIcon from "@mui/icons-material/Add";
import { useQuery } from "@tanstack/react-query";
import PageHeader from "../components/PageHeader";
import FollowUpList from "../components/FollowUpList";
import FollowUpDialog from "../components/FollowUpDialog";
import LoadingIndicator from "../components/LoadingIndicator";
import { api } from "../services/api";

const TABS = [
  { key: "pending", label: "Pending", empty: "Nothing pending. Add a follow-up to keep a lead moving." },
  { key: "overdue", label: "Overdue", empty: "You're all caught up." },
  { key: "completed", label: "Completed", empty: "Completed follow-ups appear here." },
];

export default function FollowUps() {
  const [tab, setTab] = useState("pending");
  const [adding, setAdding] = useState(false);
  const { data, isLoading, isError } = useQuery({ queryKey: ["followups", tab], queryFn: () => api.followUps(tab) });
  const current = TABS.find((t) => t.key === tab)!;

  return (
    <>
      <PageHeader title="Follow-ups" subtitle="Reminders for the next step on each lead"
        actions={<Button startIcon={<AddIcon />} variant="contained" onClick={() => setAdding(true)}>Add follow-up</Button>} />
      <Paper>
        <Tabs value={tab} onChange={(_, v) => setTab(v)} sx={{ px: 2, borderBottom: "1px solid #DDE4E2" }}>
          {TABS.map((t) => <Tab key={t.key} value={t.key} label={t.label} />)}
        </Tabs>
        {isLoading ? <LoadingIndicator /> : isError
          ? <Alert severity="error">Could not load follow-ups.</Alert>
          : <FollowUpList items={data ?? []} empty={current.empty} />}
      </Paper>
      <FollowUpDialog open={adding} onClose={() => setAdding(false)} />
    </>
  );
}
