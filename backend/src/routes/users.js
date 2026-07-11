const express = require("express");
const { db, logAudit, GOAL_SELECT, getUserById } = require("../db");
const { authRequired } = require("../middleware/auth");
const { computeBmi, computeCalorieGoal } = require("../utils/calc");

const router = express.Router();

function publicUser(u) {
  const { password_hash, reset_otp, reset_otp_expires, ...rest } = u;
  return rest;
}

router.get("/me", authRequired, (req, res) => {
  res.json({ user: publicUser(req.user) });
});

// FR04 - Cập nhật hồ sơ cá nhân
router.put("/me", authRequired, (req, res) => {
  const { name, age, gender, height_cm, weight_kg, activity_level } = req.body;
  if (height_cm !== undefined && (height_cm <= 0 || height_cm > 260)) {
    return res.status(400).json({ error: "Chiều cao không hợp lệ" });
  }
  if (weight_kg !== undefined && (weight_kg <= 0 || weight_kg > 400)) {
    return res.status(400).json({ error: "Cân nặng không hợp lệ" });
  }
  const current = req.user;
  db.prepare(`UPDATE nguoi_dung SET ho_ten = ? WHERE tai_khoan_id = ?`).run(name ?? current.name, current.id);
  db.prepare(
    `UPDATE ho_so_suc_khoe SET tuoi = ?, gioi_tinh = ?, chieu_cao = ?, can_nang_hien_tai = ?, muc_van_dong = ?
     WHERE nguoi_dung_id = (SELECT id FROM nguoi_dung WHERE tai_khoan_id = ?)`
  ).run(
    age ?? current.age,
    gender ?? current.gender,
    height_cm ?? current.height_cm,
    weight_kg ?? current.weight_kg,
    activity_level ?? current.activity_level,
    current.id
  );
  logAudit(current.id, "UPDATE_PROFILE", "nguoi_dung", current.id, req.body);
  const updated = getUserById(current.id);
  res.json({ user: publicUser(updated) });
});

// FR06 - Tính toán chỉ số BMI
router.get("/me/bmi", authRequired, (req, res) => {
  const result = computeBmi(req.user.height_cm, req.user.weight_kg);
  if (!result) return res.status(400).json({ error: "Vui lòng cập nhật chiều cao và cân nặng hợp lệ trước" });
  res.json(result);
});

// FR05 - Thiết lập mục tiêu sức khỏe
router.put("/me/goal", authRequired, (req, res) => {
  const { goal_type, target_weight_kg, target_date } = req.body;
  const u = req.user;
  if (!u.height_cm || !u.weight_kg || !u.age || !u.gender) {
    return res.status(400).json({ error: "Cần cập nhật hồ sơ cá nhân (tuổi, giới tính, chiều cao, cân nặng) trước khi thiết lập mục tiêu" });
  }
  if (!["lose", "gain", "maintain", "improve"].includes(goal_type)) {
    return res.status(400).json({ error: "Mục tiêu không hợp lệ" });
  }
  const calc = computeCalorieGoal({
    age: u.age,
    gender: u.gender,
    heightCm: u.height_cm,
    weightKg: u.weight_kg,
    activityLevel: u.activity_level,
    goalType: goal_type,
  });
  const existing = db.prepare("SELECT id FROM muc_tieu_suc_khoe WHERE tai_khoan_id = ?").get(u.id);
  if (existing) {
    db.prepare(
      `UPDATE muc_tieu_suc_khoe SET loai_muc_tieu=?, can_nang_muc_tieu=?, ngay_muc_tieu=?, calo_muc_tieu=?, protein_muc_tieu=?, carb_muc_tieu=?, chat_beo_muc_tieu=?, ngay_cap_nhat = datetime('now') WHERE tai_khoan_id = ?`
    ).run(goal_type, target_weight_kg ?? null, target_date ?? null, calc.calorie_target, calc.protein_g, calc.carbs_g, calc.fat_g, u.id);
  } else {
    db.prepare(
      `INSERT INTO muc_tieu_suc_khoe (tai_khoan_id, loai_muc_tieu, can_nang_muc_tieu, ngay_muc_tieu, calo_muc_tieu, protein_muc_tieu, carb_muc_tieu, chat_beo_muc_tieu) VALUES (?,?,?,?,?,?,?,?)`
    ).run(u.id, goal_type, target_weight_kg ?? null, target_date ?? null, calc.calorie_target, calc.protein_g, calc.carbs_g, calc.fat_g);
  }
  logAudit(u.id, "SET_GOAL", "muc_tieu_suc_khoe", u.id, req.body);
  const goal = db.prepare(`${GOAL_SELECT} WHERE tai_khoan_id = ?`).get(u.id);
  res.json({ goal, calc });
});

router.get("/me/goal", authRequired, (req, res) => {
  const goal = db.prepare(`${GOAL_SELECT} WHERE tai_khoan_id = ?`).get(req.user.id);
  if (!goal) return res.status(404).json({ error: "Chưa thiết lập mục tiêu sức khỏe" });
  res.json({ goal });
});

// FR07 - Gợi ý nhu cầu calo hằng ngày (tính lại theo dữ liệu hiện tại, không cần lưu)
router.get("/me/calorie-suggestion", authRequired, (req, res) => {
  const u = req.user;
  const goal = db.prepare(`${GOAL_SELECT} WHERE tai_khoan_id = ?`).get(u.id);
  if (!u.height_cm || !u.weight_kg || !u.age || !u.gender) {
    return res.status(400).json({ error: "Thiếu thông tin cá nhân (tuổi/giới tính/chiều cao/cân nặng)" });
  }
  if (!goal) return res.status(400).json({ error: "Vui lòng thiết lập mục tiêu sức khỏe trước" });
  const calc = computeCalorieGoal({
    age: u.age,
    gender: u.gender,
    heightCm: u.height_cm,
    weightKg: u.weight_kg,
    activityLevel: u.activity_level,
    goalType: goal.goal_type,
  });
  res.json(calc);
});

module.exports = router;
