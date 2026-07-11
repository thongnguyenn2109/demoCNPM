const express = require("express");
const { db, logAudit, NOTIFICATION_SELECT, AUDIT_SELECT, getAllUsers, getUserById } = require("../db");
const { authRequired, adminRequired } = require("../middleware/auth");

const router = express.Router();

function publicUser(u) {
  const { password_hash, reset_otp, reset_otp_expires, ...rest } = u;
  return rest;
}

// FR24 - Quản lý người dùng: xem danh sách
router.get("/users", authRequired, adminRequired, (req, res) => {
  const rows = getAllUsers();
  res.json({ users: rows.map(publicUser) });
});

// FR24 - Khóa / mở khóa tài khoản
router.put("/users/:id/lock", authRequired, adminRequired, (req, res) => {
  const target = getUserById(req.params.id);
  if (!target) return res.status(404).json({ error: "Không tìm thấy người dùng" });
  db.prepare("UPDATE tai_khoan SET bi_khoa = 1 WHERE id = ?").run(target.id);
  logAudit(req.user.id, "LOCK_USER", "tai_khoan", target.id);
  res.json({ message: "Đã khóa tài khoản", user: publicUser(getUserById(target.id)) });
});

router.put("/users/:id/unlock", authRequired, adminRequired, (req, res) => {
  const target = getUserById(req.params.id);
  if (!target) return res.status(404).json({ error: "Không tìm thấy người dùng" });
  db.prepare("UPDATE tai_khoan SET bi_khoa = 0 WHERE id = ?").run(target.id);
  logAudit(req.user.id, "UNLOCK_USER", "tai_khoan", target.id);
  res.json({ message: "Đã mở khóa tài khoản", user: publicUser(getUserById(target.id)) });
});

// FR25 - Quản lý thông báo hệ thống: tạo & gửi thông báo (admin)
router.post("/notifications", authRequired, adminRequired, (req, res) => {
  const { title, message, target_user_id, category } = req.body;
  if (!title || !message) return res.status(400).json({ error: "Thiếu tiêu đề hoặc nội dung thông báo" });
  const info = db
    .prepare(
      `INSERT INTO thong_bao (tieu_de, noi_dung, nguoi_nhan_id, loai, nguoi_gui) VALUES (?,?,?,?,?)`
    )
    .run(title, message, target_user_id || null, category || "system", req.user.id);
  logAudit(req.user.id, "CREATE_NOTIFICATION", "thong_bao", info.lastInsertRowid, req.body);
  res.status(201).json({ notification: db.prepare(`${NOTIFICATION_SELECT} WHERE id = ?`).get(info.lastInsertRowid) });
});

router.get("/notifications", authRequired, adminRequired, (req, res) => {
  const rows = db.prepare(`${NOTIFICATION_SELECT} ORDER BY ngay_tao DESC`).all();
  res.json({ notifications: rows });
});

router.delete("/notifications/:id", authRequired, adminRequired, (req, res) => {
  db.prepare("DELETE FROM thong_bao WHERE id = ?").run(req.params.id);
  logAudit(req.user.id, "DELETE_NOTIFICATION", "thong_bao", req.params.id);
  res.json({ message: "Đã xóa thông báo" });
});

// Audit log (NFR13 - khả năng kiểm toán) - admin xem log thao tác hệ thống
router.get("/audit-logs", authRequired, adminRequired, (req, res) => {
  const rows = db.prepare(`${AUDIT_SELECT} ORDER BY ngay_tao DESC LIMIT 200`).all();
  res.json({ logs: rows });
});

module.exports = router;
