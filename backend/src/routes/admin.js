const express = require("express");
const { db, logAudit } = require("../db");
const { authRequired, adminRequired } = require("../middleware/auth");

const router = express.Router();

function publicUser(u) {
  const { password_hash, reset_otp, reset_otp_expires, ...rest } = u;
  return rest;
}

// FR24 - Quản lý người dùng: xem danh sách
router.get("/users", authRequired, adminRequired, (req, res) => {
  const rows = db.prepare("SELECT * FROM users ORDER BY created_at DESC").all();
  res.json({ users: rows.map(publicUser) });
});

// FR24 - Khóa / mở khóa tài khoản
router.put("/users/:id/lock", authRequired, adminRequired, (req, res) => {
  const target = db.prepare("SELECT * FROM users WHERE id = ?").get(req.params.id);
  if (!target) return res.status(404).json({ error: "Không tìm thấy người dùng" });
  db.prepare("UPDATE users SET locked = 1 WHERE id = ?").run(target.id);
  logAudit(req.user.id, "LOCK_USER", "users", target.id);
  res.json({ message: "Đã khóa tài khoản", user: publicUser(db.prepare("SELECT * FROM users WHERE id = ?").get(target.id)) });
});

router.put("/users/:id/unlock", authRequired, adminRequired, (req, res) => {
  const target = db.prepare("SELECT * FROM users WHERE id = ?").get(req.params.id);
  if (!target) return res.status(404).json({ error: "Không tìm thấy người dùng" });
  db.prepare("UPDATE users SET locked = 0 WHERE id = ?").run(target.id);
  logAudit(req.user.id, "UNLOCK_USER", "users", target.id);
  res.json({ message: "Đã mở khóa tài khoản", user: publicUser(db.prepare("SELECT * FROM users WHERE id = ?").get(target.id)) });
});

// FR25 - Quản lý thông báo hệ thống: tạo & gửi thông báo (admin)
router.post("/notifications", authRequired, adminRequired, (req, res) => {
  const { title, message, target_user_id, category } = req.body;
  if (!title || !message) return res.status(400).json({ error: "Thiếu tiêu đề hoặc nội dung thông báo" });
  const info = db
    .prepare(
      `INSERT INTO notifications (title, message, target_user_id, category, created_by) VALUES (?,?,?,?,?)`
    )
    .run(title, message, target_user_id || null, category || "system", req.user.id);
  logAudit(req.user.id, "CREATE_NOTIFICATION", "notifications", info.lastInsertRowid, req.body);
  res.status(201).json({ notification: db.prepare("SELECT * FROM notifications WHERE id = ?").get(info.lastInsertRowid) });
});

router.get("/notifications", authRequired, adminRequired, (req, res) => {
  const rows = db.prepare("SELECT * FROM notifications ORDER BY created_at DESC").all();
  res.json({ notifications: rows });
});

router.delete("/notifications/:id", authRequired, adminRequired, (req, res) => {
  db.prepare("DELETE FROM notifications WHERE id = ?").run(req.params.id);
  logAudit(req.user.id, "DELETE_NOTIFICATION", "notifications", req.params.id);
  res.json({ message: "Đã xóa thông báo" });
});

// Audit log (NFR13 - khả năng kiểm toán) - admin xem log thao tác hệ thống
router.get("/audit-logs", authRequired, adminRequired, (req, res) => {
  const rows = db.prepare("SELECT * FROM audit_logs ORDER BY created_at DESC LIMIT 200").all();
  res.json({ logs: rows });
});

module.exports = router;
