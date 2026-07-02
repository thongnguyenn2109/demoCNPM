const express = require("express");
const { db, logAudit } = require("../db");
const { authRequired, expertOrAdminRequired } = require("../middleware/auth");

const router = express.Router();

// FR22 - Người dùng gửi thông tin dinh dưỡng để chuyên gia xem và góp ý
router.post("/", authRequired, (req, res) => {
  const { message, shareData } = req.body;
  if (!message || !message.trim()) {
    return res.status(400).json({ error: "Vui lòng nhập nội dung cần tư vấn" });
  }
  const info = db
    .prepare(
      `INSERT INTO consult_messages (thread_user_id, sender_id, sender_role, message, shared_snapshot, status)
       VALUES (?,?,?,?,?, 'pending')`
    )
    .run(req.user.id, req.user.id, "user", message.trim(), shareData ? JSON.stringify(shareData) : null);
  logAudit(req.user.id, "SEND_CONSULT_REQUEST", "consult_messages", info.lastInsertRowid);
  res.status(201).json({ message_row: db.prepare("SELECT * FROM consult_messages WHERE id = ?").get(info.lastInsertRowid) });
});

// Xem toàn bộ hội thoại tư vấn của chính mình
router.get("/", authRequired, (req, res) => {
  const rows = db
    .prepare("SELECT * FROM consult_messages WHERE thread_user_id = ? ORDER BY created_at")
    .all(req.user.id);
  res.json({ thread: rows });
});

// Chuyên gia/Admin: xem danh sách tất cả các hội thoại (nhóm theo user)
router.get("/all", authRequired, expertOrAdminRequired, (req, res) => {
  const rows = db
    .prepare(
      `SELECT c.*, u.name as user_name FROM consult_messages c
       JOIN users u ON u.id = c.thread_user_id
       ORDER BY c.created_at DESC`
    )
    .all();
  res.json({ messages: rows });
});

router.get("/thread/:userId", authRequired, expertOrAdminRequired, (req, res) => {
  const rows = db
    .prepare("SELECT * FROM consult_messages WHERE thread_user_id = ? ORDER BY created_at")
    .all(req.params.userId);
  res.json({ thread: rows });
});

// Chuyên gia trả lời
router.post("/thread/:userId/reply", authRequired, expertOrAdminRequired, (req, res) => {
  const { message } = req.body;
  if (!message || !message.trim()) return res.status(400).json({ error: "Vui lòng nhập nội dung trả lời" });
  const info = db
    .prepare(
      `INSERT INTO consult_messages (thread_user_id, sender_id, sender_role, message, status)
       VALUES (?,?,?,?, 'answered')`
    )
    .run(req.params.userId, req.user.id, "expert", message.trim());
  db.prepare("UPDATE consult_messages SET status = 'answered' WHERE thread_user_id = ?").run(req.params.userId);
  logAudit(req.user.id, "REPLY_CONSULT", "consult_messages", info.lastInsertRowid);
  res.status(201).json({ message_row: db.prepare("SELECT * FROM consult_messages WHERE id = ?").get(info.lastInsertRowid) });
});

module.exports = router;
