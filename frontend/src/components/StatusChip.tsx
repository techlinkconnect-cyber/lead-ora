import { Chip } from "@mui/material";
import type { LeadStatus } from "../services/api";
import { stageOf } from "../utils/format";

export default function StatusChip({ status }: { status: LeadStatus }) {
  const s = stageOf(status);
  return <Chip size="small" label={s.label} sx={{ bgcolor: `${s.color}1F`, color: s.color, fontWeight: 700 }} />;
}
