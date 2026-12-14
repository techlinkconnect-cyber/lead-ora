import { Box, CircularProgress } from "@mui/material";

export default function LoadingIndicator() {
  return <Box sx={{ display: "grid", placeItems: "center", p: 3 }}><CircularProgress size={24} aria-label="Loading" /></Box>;
}
