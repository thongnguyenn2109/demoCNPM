const express = require("express");
const { db, logAudit } = require("../db");
const { authRequired } = require("../middleware/auth");
const { todayStr } = require("../utils/calc");

const router = express.Router();

// FR14 - Ghi nhận lượng nước uống
router.post("/", authRequired, (req, res) => {
  const { date, glasses } = req.body;
  const d = date || todayStr();
  const g = Number(glasses);
  if (!Number.isFinite(g) || g < 0 || g > 40) {
    return res.status(400).json({ error: "Lượng nước không hợp lệ" });
  }
  db.prepare(
    `INSERT INTO water_logs (user_id, date, glasses) VALUES (?,?,?)
     ON CONFLICT(user_id, date) DO UPDATE SET glasses = excluded.glasses, updated_at = datetime('now')`
  ).run(req.user.id, d, g);
  logAudit(req.user.id, "LOG_WATER", "water_logs", null, { date: d, glasses: g });
  res.json({ date: d, glasses: g });
});

router.get("/", authRequired, (req, res) => {
  const d = req.query.date || todayStr();
  const row = db.prepare("SELECT * FROM water_logs WHERE user_id = ? AND date = ?").get(req.user.id, d);
  res.json({ date: d, glasses: row ? row.glasses : 0 });
});

router.get("/history", authRequired, (req, res) => {
  const days = Number(req.query.days) || 14;
  const rows = db
    .prepare(`SELECT date, glasses FROM water_logs WHERE user_id = ? ORDER BY date DESC LIMIT ?`)
    .all(req.user.id, days);
  res.json({ history: rows.reverse() });
});

// FR15 - Nhắc nhở uống nước
router.get("/reminder", authRequired, (req, res) => {
  let row = db.prepare("SELECT * FROM water_reminders WHERE user_id = ?").get(req.user.id);
  if (!row) {
    db.prepare(
      `INSERT INTO water_reminders (user_id, enabled, interval_minutes, start_time, end_time) VALUES (?,1,120,'08:00','21:00')`
    ).run(req.user.id);
    row = db.prepare("SELECT * FROM water_reminders WHERE user_id = ?").get(req.user.id);
  }
  res.json({ reminder: row });
});

router.put("/reminder", authRequired, (req, res) => {
  const { enabled, interval_minutes, start_time, end_time } = req.body;
  db.prepare("SELECT * FROM water_reminders WHERE user_id = ?").get(req.user.id) ||
    db.prepare("INSERT INTO water_reminders (user_id) VALUES (?)").run(req.user.id);
  db.prepare(
    `UPDATE water_reminders SET enabled=?, interval_minutes=?, start_time=?, end_time=? WHERE user_id=?`
  ).run(enabled ? 1 : 0, interval_minutes || 120, start_time || "08:00", end_time || "21:00", req.user.id);
  logAudit(req.user.id, "SET_WATER_REMINDER", "water_reminders", req.user.id, req.body);
  res.json({ reminder: db.prepare("SELECT * FROM water_reminders WHERE user_id = ?").get(req.user.id) });
});

module.exports = router;
