const jwt = require("jsonwebtoken");
const { db } = require("../db");

const JWT_SECRET = process.env.JWT_SECRET || "nutritrack-demo-secret-key-change-me";

function authRequired(req, res, next) {
  const header = req.headers.authorization || "";
  const token = header.startsWith("Bearer ") ? header.slice(7) : null;
  if (!token) return res.status(401).json({ error: "Thiếu token xác thực" });
  try {
    const payload = jwt.verify(token, JWT_SECRET);
    const user = db.prepare("SELECT * FROM users WHERE id = ?").get(payload.uid);
    if (!user) return res.status(401).json({ error: "Tài khoản không tồn tại" });
    if (user.locked) return res.status(403).json({ error: "Tài khoản đã bị khóa" });
    delete user.password_hash;
    req.user = user;
    next();
  } catch (e) {
    return res.status(401).json({ error: "Token không hợp lệ hoặc đã hết hạn" });
  }
}

function adminRequired(req, res, next) {
  if (!req.user || req.user.role !== "admin") {
    return res.status(403).json({ error: "Chỉ quản trị viên mới có quyền truy cập" });
  }
  next();
}

function expertOrAdminRequired(req, res, next) {
  if (!req.user || !["expert", "admin"].includes(req.user.role)) {
    return res.status(403).json({ error: "Chỉ chuyên gia hoặc quản trị viên mới có quyền truy cập" });
  }
  next();
}

module.exports = { authRequired, adminRequired, expertOrAdminRequired, JWT_SECRET };
