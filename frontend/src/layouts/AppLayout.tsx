import { useState, type ReactNode } from "react";
import { NavLink, useNavigate } from "react-router-dom";
import { Avatar, Box, Drawer, IconButton, List, ListItemButton, ListItemIcon, ListItemText, Toolbar, Typography, useMediaQuery } from "@mui/material";
import DashboardIcon from "@mui/icons-material/SpaceDashboardOutlined";
import PeopleIcon from "@mui/icons-material/PeopleAltOutlined";
import ViewKanbanIcon from "@mui/icons-material/ViewKanbanOutlined";
import EventIcon from "@mui/icons-material/EventAvailableOutlined";
import GroupsIcon from "@mui/icons-material/GroupsOutlined";
import LogoutIcon from "@mui/icons-material/LogoutOutlined";
import MenuIcon from "@mui/icons-material/Menu";
import NotificationsIcon from "@mui/icons-material/NotificationsOutlined";
import SettingsIcon from "@mui/icons-material/SettingsOutlined";
import SupportIcon from "@mui/icons-material/SupportAgentOutlined";
import AdminIcon from "@mui/icons-material/AdminPanelSettingsOutlined";
import { Badge } from "@mui/material";
import { useQuery } from "@tanstack/react-query";
import { useAuth } from "../hooks/useAuth";
import { INK } from "../theme";
import { api } from "../services/api";

const NAV = [
  { to: "/", label: "Dashboard", icon: <DashboardIcon /> },
  { to: "/leads", label: "Leads", icon: <PeopleIcon /> },
  { to: "/pipeline", label: "Pipeline", icon: <ViewKanbanIcon /> },
  { to: "/follow-ups", label: "Follow-ups", icon: <EventIcon /> },
  { to: "/notifications", label: "Notifications", icon: <NotificationsIcon /> },
  { to: "/settings", label: "Settings", icon: <SettingsIcon /> },
  { to: "/team", label: "Team", icon: <GroupsIcon /> },
  { to: "/support", label: "Support", icon: <SupportIcon /> },
];
const WIDTH = 232;

export default function AppLayout({ children }: { children: ReactNode }) {
  const { user, organization, platformAdmin, signOut } = useAuth();
  const nav = useNavigate();
  const wide = useMediaQuery("(min-width:900px)");
  const [open, setOpen] = useState(false);
  const notifications = useQuery({ queryKey: ["notifications"], queryFn: api.notifications, refetchInterval: 30000 });
  const unreadCount = (notifications.data ?? []).filter((item) => !item.readAt).length;

  const menu = (
    <Box sx={{ bgcolor: INK, color: "#fff", height: "100%", display: "flex", flexDirection: "column", width: WIDTH }}>
      <Box sx={{ px: 2.5, py: 2.5 }}>
        <Typography sx={{ fontWeight: 800, fontSize: 22, letterSpacing: "-0.03em" }}>
          Lead<span style={{ color: "#3DD6B5" }}>Ora</span>
        </Typography>
        <Typography variant="caption" sx={{ color: "#8FA6AD" }}>{organization}</Typography>
      </Box>
      <List sx={{ px: 1.5, flex: 1 }}>
        {[...NAV, ...(platformAdmin ? [{ to: "/platform-admins", label: "All admins", icon: <AdminIcon /> }] : [])].map((n) => (
          <ListItemButton
            key={n.to} component={NavLink} to={n.to} end={n.to === "/"} onClick={() => setOpen(false)}
            sx={{ borderRadius: 1.5, mb: 0.5, color: "#B9C9CD", "&.active": { bgcolor: "rgba(61,214,181,.14)", color: "#fff" }, "&:hover": { bgcolor: "rgba(255,255,255,.06)" } }}
          >
            <ListItemIcon sx={{ color: "inherit", minWidth: 38 }}>
              {n.to === "/notifications" ? (
                <Badge badgeContent={unreadCount} color="error" max={99}>{n.icon}</Badge>
              ) : n.icon}
            </ListItemIcon>
            <ListItemText primary={n.label} primaryTypographyProps={{ fontWeight: 600, fontSize: 14 }} />
          </ListItemButton>
        ))}
      </List>
      <Box sx={{ p: 2, display: "flex", alignItems: "center", gap: 1.5, borderTop: "1px solid rgba(255,255,255,.1)" }}>
        <Avatar sx={{ width: 32, height: 32, bgcolor: "#3DD6B5", color: INK, fontSize: 14, fontWeight: 800 }}>{user?.name[0]?.toUpperCase()}</Avatar>
        <Box sx={{ flex: 1, minWidth: 0 }}>
          <Typography noWrap sx={{ fontSize: 13, fontWeight: 700 }}>{user?.name}</Typography>
          <Typography noWrap variant="caption" sx={{ color: "#8FA6AD" }}>{user?.role === "ADMIN" ? "Admin" : "Member"}</Typography>
        </Box>
        <IconButton aria-label="Sign out" size="small" sx={{ color: "#B9C9CD" }} onClick={() => { signOut(); nav("/login"); }}>
          <LogoutIcon fontSize="small" />
        </IconButton>
      </Box>
    </Box>
  );

  return (
    <Box sx={{ display: "flex", minHeight: "100%" }}>
      {wide ? (
        <Drawer variant="permanent" sx={{ width: WIDTH, "& .MuiDrawer-paper": { width: WIDTH, border: 0 } }}>{menu}</Drawer>
      ) : (
        <Drawer open={open} onClose={() => setOpen(false)} sx={{ "& .MuiDrawer-paper": { border: 0 } }}>{menu}</Drawer>
      )}
      <Box component="main" sx={{ flex: 1, minWidth: 0, p: { xs: 2, md: 4 } }}>
        {!wide && (
          <Toolbar disableGutters sx={{ mb: 1 }}>
            <IconButton aria-label="Open menu" onClick={() => setOpen(true)}><MenuIcon /></IconButton>
          </Toolbar>
        )}
        {children}
      </Box>
    </Box>
  );
}
