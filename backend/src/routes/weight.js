const express = require("express");
const { db, logAudit } = require("../db");
const { authRequired } = require("../middleware/auth");
const { todayStr } = require("../utils/calc");

const router = express.Router();

// FR16 - Ghi nhận cân nặng theo ngày/tuần
router.post("/", authRequired, (req, res) => {
  const { date, weight_kg, note } = req.body;
  const d = date || todayStr();
  const w = Number(weight_kg);
  if (!Number.isFinite(w) || w <= 0 || w > 400) {
    return res.status(400).json({ error: "Cân nặng không hợp lệ" });
  }
  const existing = db.prepare("SELECT * FROM weight_logs WHERE user_id = ? AND date = ?").get(req.user.id, d);
  db.prepare(
    `INSERT INTO weight_logs (user_id, date, weight_kg, note) VALUES (?,?,?,?)
     ON CONFLICT(user_id, date) DO UPDATE SET weight_kg = excluded.weight_kg, note = excluded.note`
  ).run(req.user.id, d, w, note || null);
  // giữ hồ sơ người dùng đồng bộ với lần cân gần nhất
  db.prepare("UPDATE users SET weight_kg = ? WHERE id = ?").run(w, req.user.id);
  logAudit(req.user.id, "LOG_WEIGHT", "weight_logs", null, { date: d, weight_kg: w });
  res.status(existing ? 200 : 201).json({
    date: d,
    weight_kg: w,
    updated_existing: !!existing,
  });
});

// FR17 - Theo dõi tiến độ mục tiêu (lịch sử cân nặng)
router.get("/history", authRequired, (req, res) => {
  const range = req.query.range || "week"; // week|month|year
  const days = range === "year" ? 365 : range === "month" ? 30 : 7;
  const rows = db
    .prepare(`SELECT date, weight_kg FROM weight_logs WHERE user_id = ? ORDER BY date DESC LIMIT ?`)
    .all(req.user.id, days);
  const history = rows.reverse();
  const goal = db.prepare("SELECT * FROM goals WHERE user_id = ?").get(req.user.id);
  let progress_pct = null;
  if (goal && goal.target_weight_kg && history.length > 0) {
    const start = history[0].weight_kg;
    const current = history[history.length - 1].weight_kg;
    const totalDelta = goal.target_weight_kg - start;
    const currentDelta = current - start;
    progress_pct = totalDelta === 0 ? 100 : Math.max(0, Math.min(100, Math.round((currentDelta / totalDelta) * 100)));
  }
  res.json({ history, target_weight_kg: goal ? goal.target_weight_kg : null, progress_pct });
});

module.exports = router;
