const express = require("express");
const bcrypt = require("bcryptjs");
const jwt = require("jsonwebtoken");
const { db, logAudit, getUserByEmail, getUserByPhone, getUserById, createAccount } = require("../db");
const { JWT_SECRET } = require("../middleware/auth");

const router = express.Router();

function signToken(user) {
  return jwt.sign({ uid: user.id, role: user.role }, JWT_SECRET, { expiresIn: "30d" });
}

function publicUser(u) {
  const { password_hash, reset_otp, reset_otp_expires, ...rest } = u;
  return rest;
}

// FR01 - Đăng ký tài khoản (email hoặc số điện thoại; "Google" được mô phỏng bằng googleToken giả lập)
router.post("/register", (req, res) => {
  const { name, email, phone, password, googleToken } = req.body;
  if (!name || (!email && !phone && !googleToken) || (!password && !googleToken)) {
    return res.status(400).json({ error: "Thiếu thông tin đăng ký (họ tên và email/SĐT + mật khẩu)" });
  }
  if (email && getUserByEmail(email)) {
    return res.status(409).json({ error: "Email đã được sử dụng" });
  }
  if (phone && getUserByPhone(phone)) {
    return res.status(409).json({ error: "Số điện thoại đã được sử dụng" });
  }
  const finalEmail = email || (googleToken ? `${googleToken}@google.demo` : null);
  const password_hash = bcrypt.hashSync(password || googleToken || "google-oauth", 10);
  const newId = createAccount({ name, email: finalEmail, phone, password_hash, role: "user" });
  const user = getUserById(newId);
  logAudit(user.id, "REGISTER", "tai_khoan", user.id);
  res.status(201).json({ token: signToken(user), user: publicUser(user) });
});

// FR02 - Đăng nhập hệ thống
router.post("/login", (req, res) => {
  const { email, phone, password } = req.body;
  if ((!email && !phone) || !password) {
    return res.status(400).json({ error: "Thiếu email/số điện thoại hoặc mật khẩu" });
  }
  const user = email ? getUserByEmail(email) : getUserByPhone(phone);
  if (!user) return res.status(401).json({ error: "Tài khoản không tồn tại" });
  if (user.locked) return res.status(403).json({ error: "Tài khoản đã bị khóa, vui lòng liên hệ quản trị viên" });
  if (!bcrypt.compareSync(password, user.password_hash)) {
    return res.status(401).json({ error: "Mật khẩu không chính xác" });
  }
  logAudit(user.id, "LOGIN", "tai_khoan", user.id);
  res.json({ token: signToken(user), user: publicUser(user) });
});

// FR03 - Quên mật khẩu: bước 1, gửi OTP (mô phỏng - trả OTP về response để demo offline)
router.post("/forgot-password", (req, res) => {
  const { email } = req.body;
  if (!email) return res.status(400).json({ error: "Thiếu email" });
  const user = getUserByEmail(email);
  if (!user) return res.status(404).json({ error: "Không tìm thấy tài khoản với email này" });
  const otp = String(Math.floor(100000 + Math.random() * 900000));
  const expires = Date.now() + 10 * 60 * 1000;
  db.prepare("UPDATE tai_khoan SET ma_otp_dat_lai = ?, han_otp_dat_lai = ? WHERE id = ?").run(otp, expires, user.id);
  // Trong thực tế: gửi OTP qua email/SMS. Demo: trả OTP kèm response để giáo viên/bạn kiểm thử ngay.
  res.json({ message: "Mã OTP đã được gửi tới email của bạn", demo_otp: otp });
});

// FR03 - Quên mật khẩu: bước 2, xác thực OTP và đặt lại mật khẩu
router.post("/reset-password", (req, res) => {
  const { email, otp, newPassword } = req.body;
  if (!email || !otp || !newPassword) return res.status(400).json({ error: "Thiếu thông tin" });
  const user = getUserByEmail(email);
  if (!user || user.reset_otp !== otp || Date.now() > (user.reset_otp_expires || 0)) {
    return res.status(400).json({ error: "Mã OTP không hợp lệ hoặc đã hết hạn" });
  }
  const password_hash = bcrypt.hashSync(newPassword, 10);
  db.prepare("UPDATE tai_khoan SET mat_khau_hash = ?, ma_otp_dat_lai = NULL, han_otp_dat_lai = NULL WHERE id = ?").run(
    password_hash,
    user.id
  );
  logAudit(user.id, "RESET_PASSWORD", "tai_khoan", user.id);
  res.json({ message: "Đặt lại mật khẩu thành công" });
});

module.exports = router;
