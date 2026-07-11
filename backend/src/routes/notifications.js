const express = require("express");
const { db, NOTIFICATION_SELECT } = require("../db");
const { authRequired } = require("../middleware/auth");

const router = express.Router();

// Người dùng xem thông báo hệ thống liên quan đến mình (broadcast + gửi riêng) - hỗ trợ FR25 phía người dùng
router.get("/", authRequired, (req, res) => {
  const rows = db
    .prepare(
      `${NOTIFICATION_SELECT} WHERE nguoi_nhan_id IS NULL OR nguoi_nhan_id = ? ORDER BY ngay_tao DESC LIMIT 100`
    )
    .all(req.user.id);
  res.json({ notifications: rows });
});

module.exports = router;
