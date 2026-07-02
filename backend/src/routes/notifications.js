const express = require("express");
const { db } = require("../db");
const { authRequired } = require("../middleware/auth");

const router = express.Router();

// Người dùng xem thông báo hệ thống liên quan đến mình (broadcast + gửi riêng) - hỗ trợ FR25 phía người dùng
router.get("/", authRequired, (req, res) => {
  const rows = db
    .prepare(
      `SELECT * FROM notifications WHERE target_user_id IS NULL OR target_user_id = ? ORDER BY created_at DESC LIMIT 100`
    )
    .all(req.user.id);
  res.json({ notifications: rows });
});

module.exports = router;
