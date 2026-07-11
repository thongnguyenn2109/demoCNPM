const express = require("express");
const { db, logAudit, WATER_REMINDER_SELECT } = require("../db");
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
    `INSERT INTO nuoc_uong (tai_khoan_id, ngay, so_ly) VALUES (?,?,?)
     ON CONFLICT(tai_khoan_id, ngay) DO UPDATE SET so_ly = excluded.so_ly, ngay_cap_nhat = datetime('now')`
  ).run(req.user.id, d, g);
  logAudit(req.user.id, "LOG_WATER", "nuoc_uong", null, { date: d, glasses: g });
  res.json({ date: d, glasses: g });
});

router.get("/", authRequired, (req, res) => {
  const d = req.query.date || todayStr();
  const row = db.prepare("SELECT so_ly FROM nuoc_uong WHERE tai_khoan_id = ? AND ngay = ?").get(req.user.id, d);
  res.json({ date: d, glasses: row ? row.so_ly : 0 });
});

router.get("/history", authRequired, (req, res) => {
  const days = Number(req.query.days) || 14;
  const rows = db
    .prepare(`SELECT ngay AS date, so_ly AS glasses FROM nuoc_uong WHERE tai_khoan_id = ? ORDER BY ngay DESC LIMIT ?`)
    .all(req.user.id, days);
  res.json({ history: rows.reverse() });
});

// FR15 - Nhắc nhở uống nước
router.get("/reminder", authRequired, (req, res) => {
  let row = db.prepare(`${WATER_REMINDER_SELECT} WHERE tai_khoan_id = ?`).get(req.user.id);
  if (!row) {
    db.prepare(
      `INSERT INTO nhac_nho_uong_nuoc (tai_khoan_id, bat, khoang_phut, gio_bat_dau, gio_ket_thuc) VALUES (?,1,120,'08:00','21:00')`
    ).run(req.user.id);
    row = db.prepare(`${WATER_REMINDER_SELECT} WHERE tai_khoan_id = ?`).get(req.user.id);
  }
  res.json({ reminder: row });
});

router.put("/reminder", authRequired, (req, res) => {
  const { enabled, interval_minutes, start_time, end_time } = req.body;
  db.prepare("SELECT tai_khoan_id FROM nhac_nho_uong_nuoc WHERE tai_khoan_id = ?").get(req.user.id) ||
    db.prepare("INSERT INTO nhac_nho_uong_nuoc (tai_khoan_id) VALUES (?)").run(req.user.id);
  db.prepare(
    `UPDATE nhac_nho_uong_nuoc SET bat=?, khoang_phut=?, gio_bat_dau=?, gio_ket_thuc=? WHERE tai_khoan_id=?`
  ).run(enabled ? 1 : 0, interval_minutes || 120, start_time || "08:00", end_time || "21:00", req.user.id);
  logAudit(req.user.id, "SET_WATER_REMINDER", "nhac_nho_uong_nuoc", req.user.id, req.body);
  res.json({ reminder: db.prepare(`${WATER_REMINDER_SELECT} WHERE tai_khoan_id = ?`).get(req.user.id) });
});

module.exports = router;
