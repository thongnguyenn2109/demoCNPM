const express = require("express");
const { db, logAudit, FOOD_SELECT, MEAL_DETAIL_SELECT, GOAL_SELECT } = require("../db");
const { authRequired } = require("../middleware/auth");
const { todayStr } = require("../utils/calc");

const router = express.Router();
const MEAL_TYPES = ["breakfast", "lunch", "dinner", "snack"];

/** Tìm dòng bua_an (ngày + loại bữa) của user, tạo mới nếu chưa có, trả về id. */
function findOrCreateBuaAn(userId, date, mealType) {
  const existing = db
    .prepare("SELECT id FROM bua_an WHERE tai_khoan_id = ? AND ngay = ? AND loai_bua_an = ?")
    .get(userId, date, mealType);
  if (existing) return existing.id;
  const info = db
    .prepare("INSERT INTO bua_an (tai_khoan_id, ngay, loai_bua_an) VALUES (?,?,?)")
    .run(userId, date, mealType);
  return info.lastInsertRowid;
}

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
    const food = db.prepare(`${FOOD_SELECT} WHERE id = ?`).get(food_id);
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

  const buaAnId = findOrCreateBuaAn(req.user.id, d, meal_type);
  const info = db
    .prepare(
      `INSERT INTO chi_tiet_bua_an (bua_an_id, thuc_pham_id, ten, so_luong, calo, protein, carb, chat_beo, chat_xo)
       VALUES (?,?,?,?,?,?,?,?,?)`
    )
    .run(buaAnId, foodId, entryName, p, calories, protein_g, carbs_g, fat_g, fiber_g);
  logAudit(req.user.id, "ADD_MEAL_ENTRY", "chi_tiet_bua_an", info.lastInsertRowid, { date: d, meal_type, entryName });

  res.status(201).json({ entry: db.prepare(`${MEAL_DETAIL_SELECT} WHERE ct.id = ?`).get(info.lastInsertRowid) });
});

router.delete("/:id", authRequired, (req, res) => {
  const entry = db
    .prepare(`${MEAL_DETAIL_SELECT} WHERE ct.id = ? AND ba.tai_khoan_id = ?`)
    .get(req.params.id, req.user.id);
  if (!entry) return res.status(404).json({ error: "Không tìm thấy mục nhật ký" });
  db.prepare("DELETE FROM chi_tiet_bua_an WHERE id = ?").run(entry.id);
  logAudit(req.user.id, "DELETE_MEAL_ENTRY", "chi_tiet_bua_an", entry.id);
  res.json({ message: "Đã xóa khỏi nhật ký" });
});

// FR08 - Lấy nhật ký theo ngày, nhóm theo bữa ăn
router.get("/", authRequired, (req, res) => {
  const d = req.query.date || todayStr();
  const rows = db
    .prepare(`${MEAL_DETAIL_SELECT} WHERE ba.tai_khoan_id = ? AND ba.ngay = ? ORDER BY ct.ngay_tao`)
    .all(req.user.id, d);
  const grouped = { breakfast: [], lunch: [], dinner: [], snack: [] };
  rows.forEach((r) => grouped[r.meal_type].push(r));
  res.json({ date: d, meals: grouped });
});

// FR11 + FR12 + FR13 - Tổng calo, chất dinh dưỡng, cảnh báo vượt mức
router.get("/summary", authRequired, (req, res) => {
  const d = req.query.date || todayStr();
  const rows = db
    .prepare(`${MEAL_DETAIL_SELECT} WHERE ba.tai_khoan_id = ? AND ba.ngay = ?`)
    .all(req.user.id, d);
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

  const goal = db.prepare(`${GOAL_SELECT} WHERE tai_khoan_id = ?`).get(req.user.id);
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
