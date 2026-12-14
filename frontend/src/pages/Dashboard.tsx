import { Alert, Box, Paper, Typography } from "@mui/material";
import { useQuery } from "@tanstack/react-query";
import { Bar, BarChart, Cell, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import PageHeader from "../components/PageHeader";
import FollowUpList from "../components/FollowUpList";
import LoadingIndicator from "../components/LoadingIndicator";
import { useAuth } from "../hooks/useAuth";
import { api } from "../services/api";
import { STAGES, money } from "../utils/format";
import { SIGNAL } from "../theme";

function Stat({ label, value, color }: { label: string; value: string | number; color?: string }) {
  return (
    <Box sx={{ flex: 1, minWidth: 150, px: 3, py: 2.5, "&:not(:last-of-type)": { borderRight: { sm: "1px solid #DDE4E2" } } }}>
      <Typography color="text.secondary" sx={{ fontSize: 13, fontWeight: 600 }}>{label}</Typography>
      <Typography sx={{ fontSize: 30, fontWeight: 800, letterSpacing: "-0.02em", color: color ?? "text.primary" }}>{value}</Typography>
    </Box>
  );
}

export default function Dashboard() {
  const { user } = useAuth();
  const dash = useQuery({ queryKey: ["dashboard"], queryFn: api.dashboard });
  const upcoming = useQuery({ queryKey: ["followups", "pending"], queryFn: () => api.followUps("pending") });
  const d = dash.data;

  const chart = STAGES.map((s) => ({ name: s.label, count: d?.byStatus[s.key] ?? 0, color: s.color }));

  return (
    <>
      <PageHeader title="Dashboard" subtitle="Where your leads stand today" />
      {dash.isLoading ? <LoadingIndicator /> : dash.isError ? <Alert severity="error">Could not load the dashboard.</Alert> : d && (
        <Paper sx={{ display: "flex", flexWrap: "wrap", mb: 3 }}>
          <Stat label="Total leads" value={d.totalLeads} />
          <Stat label="Conversion rate" value={`${d.conversionRate}%`} />
          <Stat label="Open pipeline" value={money(d.pipelineValue, user?.currency)} />
          <Stat label="Due today" value={d.dueToday} />
          <Stat label="Overdue" value={d.overdueFollowUps} color={d.overdueFollowUps ? SIGNAL : undefined} />
        </Paper>
      )}
      <Box sx={{ display: "grid", gap: 3, gridTemplateColumns: { xs: "1fr", lg: "3fr 2fr" } }}>
        <Paper sx={{ p: 3 }}>
          <Typography variant="h6" sx={{ mb: 2 }}>Leads by stage</Typography>
          {dash.isLoading ? <LoadingIndicator /> : dash.isError ? <Alert severity="error">Could not load lead stages.</Alert> : <Box sx={{ height: 280 }}>
            <ResponsiveContainer>
              <BarChart data={chart} layout="vertical" margin={{ left: 16, right: 24 }}>
                <XAxis type="number" allowDecimals={false} hide />
                <YAxis type="category" dataKey="name" width={84} axisLine={false} tickLine={false} />
                <Tooltip cursor={{ fill: "#F2F5F4" }} />
                <Bar dataKey="count" radius={[0, 4, 4, 0]} label={{ position: "right", fontWeight: 700 }}>
                  {chart.map((c) => <Cell key={c.name} fill={c.color} />)}
                </Bar>
              </BarChart>
            </ResponsiveContainer>
          </Box>}
        </Paper>
        <Paper>
          <Typography variant="h6" sx={{ p: 3, pb: 1 }}>Next follow-ups</Typography>
          {upcoming.isLoading ? <LoadingIndicator /> : upcoming.isError
            ? <Alert severity="error">Could not load follow-ups.</Alert>
            : <FollowUpList items={(upcoming.data ?? []).slice(0, 6)} empty="No pending follow-ups. Add one from a lead." />}
        </Paper>
      </Box>
    </>
  );
}
