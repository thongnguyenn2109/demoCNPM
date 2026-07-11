const express = require("express");
const { db, logAudit, CONSULT_SELECT } = require("../db");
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
      `INSERT INTO tu_van_dinh_duong (chu_de_tai_khoan_id, nguoi_gui_id, vai_tro_nguoi_gui, noi_dung, du_lieu_dinh_kem, trang_thai)
       VALUES (?,?,?,?,?, 'pending')`
    )
    .run(req.user.id, req.user.id, "user", message.trim(), shareData ? JSON.stringify(shareData) : null);
  logAudit(req.user.id, "SEND_CONSULT_REQUEST", "tu_van_dinh_duong", info.lastInsertRowid);
  res.status(201).json({ message_row: db.prepare(`${CONSULT_SELECT} WHERE id = ?`).get(info.lastInsertRowid) });
});

// Xem toàn bộ hội thoại tư vấn của chính mình
router.get("/", authRequired, (req, res) => {
  const rows = db
    .prepare(`${CONSULT_SELECT} WHERE chu_de_tai_khoan_id = ? ORDER BY ngay_tao`)
    .all(req.user.id);
  res.json({ thread: rows });
});

// Chuyên gia/Admin: xem danh sách tất cả các hội thoại (nhóm theo user)
router.get("/all", authRequired, expertOrAdminRequired, (req, res) => {
  const rows = db
    .prepare(
      `SELECT c.id AS id, c.chu_de_tai_khoan_id AS thread_user_id, c.nguoi_gui_id AS sender_id,
              c.vai_tro_nguoi_gui AS sender_role, c.noi_dung AS message, c.du_lieu_dinh_kem AS shared_snapshot,
              c.trang_thai AS status, c.ngay_tao AS created_at, nd.ho_ten AS user_name
       FROM tu_van_dinh_duong c
       JOIN nguoi_dung nd ON nd.tai_khoan_id = c.chu_de_tai_khoan_id
       ORDER BY c.ngay_tao DESC`
    )
    .all();
  res.json({ messages: rows });
});

router.get("/thread/:userId", authRequired, expertOrAdminRequired, (req, res) => {
  const rows = db
    .prepare(`${CONSULT_SELECT} WHERE chu_de_tai_khoan_id = ? ORDER BY ngay_tao`)
    .all(req.params.userId);
  res.json({ thread: rows });
});

// Chuyên gia trả lời
router.post("/thread/:userId/reply", authRequired, expertOrAdminRequired, (req, res) => {
  const { message } = req.body;
  if (!message || !message.trim()) return res.status(400).json({ error: "Vui lòng nhập nội dung trả lời" });
  const info = db
    .prepare(
      `INSERT INTO tu_van_dinh_duong (chu_de_tai_khoan_id, nguoi_gui_id, vai_tro_nguoi_gui, noi_dung, trang_thai)
       VALUES (?,?,?,?, 'answered')`
    )
    .run(req.params.userId, req.user.id, "expert", message.trim());
  db.prepare("UPDATE tu_van_dinh_duong SET trang_thai = 'answered' WHERE chu_de_tai_khoan_id = ?").run(req.params.userId);
  logAudit(req.user.id, "REPLY_CONSULT", "tu_van_dinh_duong", info.lastInsertRowid);
  res.status(201).json({ message_row: db.prepare(`${CONSULT_SELECT} WHERE id = ?`).get(info.lastInsertRowid) });
});

module.exports = router;
