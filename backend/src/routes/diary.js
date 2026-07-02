const express = require("express");
const { db, logAudit } = require("../db");
const { authRequired } = require("../middleware/auth");
const { todayStr } = require("../utils/calc");

const router = express.Router();
const MEAL_TYPES = ["breakfast", "lunch", "dinner", "snack"];

// FR08 + FR10 - Ghi nhận bữa ăn / thêm thực phẩm vào nhật ký
router.post("/", authRequired, (req, res) => {
  const { date, meal_type, food_id, name, portion } = req.body;
  const d = date || todayStr();
  if (!MEAL_TYPES.includes(meal_type)) {
    return res.status(400).json({ error: "Loại bữa ăn không hợp lệ (breakfast/lunch/dinner/snack)" });
  }
  const p = Number(portion) > 0 ? Number(portion) : 1;

  let entryName, calories, protein_g, carbs_g, fat_g, fiber_g, foodId = null;

  if (food_id) {
    const food = db.prepare("SELECT * FROM foods WHERE id = ?").get(food_id);
    if (!food) return res.status(404).json({ error: "Không tìm thấy thực phẩm trong cơ sở dữ liệu" });
    foodId = food.id;
    entryName = food.name;
    calories = food.calories * p;
    protein_g = food.protein_g * p;
    carbs_g = food.carbs_g * p;
    fat_g = food.fat_g * p;
    fiber_g = food.fiber_g * p;
  } else if (name && req.body.calories !== undefined) {
    // FR05-alt: người dùng không tìm thấy món ăn -> nhập thủ công
    entryName = name;
    calories = Number(req.body.calories) * p;
    protein_g = Number(req.body.protein_g || 0) * p;
    carbs_g = Number(req.body.carbs_g || 0) * p;
    fat_g = Number(req.body.fat_g || 0) * p;
    fiber_g = Number(req.body.fiber_g || 0) * p;
  } else {
    return res.status(400).json({ error: "Cần chọn thực phẩm hoặc nhập thủ công tên + calo" });
  }

  const info = db
    .prepare(
      `INSERT INTO meal_entries (user_id, food_id, date, meal_type, name, portion, calories, protein_g, carbs_g, fat_g, fiber_g)
       VALUES (?,?,?,?,?,?,?,?,?,?,?)`
    )
    .run(req.user.id, foodId, d, meal_type, entryName, p, calories, protein_g, carbs_g, fat_g, fiber_g);
  logAudit(req.user.id, "ADD_MEAL_ENTRY", "meal_entries", info.lastInsertRowid, { date: d, meal_type, entryName });

  res.status(201).json({ entry: db.prepare("SELECT * FROM meal_entries WHERE id = ?").get(info.lastInsertRowid) });
});

router.delete("/:id", authRequired, (req, res) => {
  const entry = db.prepare("SELECT * FROM meal_entries WHERE id = ? AND user_id = ?").get(req.params.id, req.user.id);
  if (!entry) return res.status(404).json({ error: "Không tìm thấy mục nhật ký" });
  db.prepare("DELETE FROM meal_entries WHERE id = ?").run(entry.id);
  logAudit(req.user.id, "DELETE_MEAL_ENTRY", "meal_entries", entry.id);
  res.json({ message: "Đã xóa khỏi nhật ký" });
});

// FR08 - Lấy nhật ký theo ngày, nhóm theo bữa ăn
router.get("/", authRequired, (req, res) => {
  const d = req.query.date || todayStr();
  const rows = db
    .prepare("SELECT * FROM meal_entries WHERE user_id = ? AND date = ? ORDER BY created_at")
    .all(req.user.id, d);
  const grouped = { breakfast: [], lunch: [], dinner: [], snack: [] };
  rows.forEach((r) => grouped[r.meal_type].push(r));
  res.json({ date: d, meals: grouped });
});

// FR11 + FR12 + FR13 - Tổng calo, chất dinh dưỡng, cảnh báo vượt mức
router.get("/summary", authRequired, (req, res) => {
  const d = req.query.date || todayStr();
  const rows = db.prepare("SELECT * FROM meal_entries WHERE user_id = ? AND date = ?").all(req.user.id, d);
  const totals = rows.reduce(
    (acc, r) => {
      acc.calories += r.calories;
      acc.protein_g += r.protein_g;
      acc.carbs_g += r.carbs_g;
      acc.fat_g += r.fat_g;
      acc.fiber_g += r.fiber_g;
      return acc;
    },
    { calories: 0, protein_g: 0, carbs_g: 0, fat_g: 0, fiber_g: 0 }
  );
  Object.keys(totals).forEach((k) => (totals[k] = Math.round(totals[k] * 10) / 10));

  const goal = db.prepare("SELECT * FROM goals WHERE user_id = ?").get(req.user.id);
  let over_limit = false;
  let calorie_target = null;
  if (goal && goal.daily_calorie_target) {
    calorie_target = goal.daily_calorie_target;
    over_limit = totals.calories > goal.daily_calorie_target;
  }

  res.json({
    date: d,
    totals,
    calorie_target,
    remaining: calorie_target !== null ? Math.round(calorie_target - totals.calories) : null,
    over_limit,
    entry_count: rows.length,
  });
});

module.exports = router;
