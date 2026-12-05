import { createTheme } from "@mui/material/styles";

export const INK = "#10242B";
export const ACCENT = "#0E8F7E";
export const SIGNAL = "#D9480F";

export const theme = createTheme({
  palette: {
    primary: { main: ACCENT },
    error: { main: SIGNAL },
    background: { default: "#F2F5F4", paper: "#FFFFFF" },
    text: { primary: "#14262D", secondary: "#5B6B72" },
    divider: "#DDE4E2",
  },
  shape: { borderRadius: 6 },
  typography: {
    fontFamily: '"Manrope", system-ui, -apple-system, "Segoe UI", sans-serif',
    h4: { fontWeight: 800, letterSpacing: "-0.02em" },
    h5: { fontWeight: 800, letterSpacing: "-0.01em" },
    h6: { fontWeight: 700 },
    button: { textTransform: "none", fontWeight: 700 },
  },
  components: {
    MuiButton: { defaultProps: { disableElevation: true } },
    MuiPaper: { defaultProps: { elevation: 0 }, styleOverrides: { root: { border: "1px solid #DDE4E2" } } },
    MuiTableCell: { styleOverrides: { head: { fontWeight: 700, color: "#5B6B72", fontSize: 13 } } },
    MuiDialog: { defaultProps: { fullWidth: true, maxWidth: "sm" } },
  },
});
