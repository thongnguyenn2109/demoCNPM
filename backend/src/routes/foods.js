const express = require("express");
const { db, logAudit } = require("../db");
const { authRequired, adminRequired } = require("../middleware/auth");

const router = express.Router();

// FR09 - Tìm kiếm thực phẩm
router.get("/", authRequired, (req, res) => {
  const q = (req.query.q || "").trim();
  let rows;
  if (!q) {
    rows = db.prepare("SELECT * FROM foods ORDER BY name LIMIT 100").all();
  } else {
    rows = db
      .prepare("SELECT * FROM foods WHERE name LIKE ? OR category LIKE ? ORDER BY name LIMIT 50")
      .all(`%${q}%`, `%${q}%`);
  }
  res.json({ foods: rows, count: rows.length });
});

router.get("/:id", authRequired, (req, res) => {
  const food = db.prepare("SELECT * FROM foods WHERE id = ?").get(req.params.id);
  if (!food) return res.status(404).json({ error: "Không tìm thấy thực phẩm" });
  res.json({ food });
});

// FR23 - Quản lý cơ sở dữ liệu thực phẩm (admin)
router.post("/", authRequired, adminRequired, (req, res) => {
  const { name, category, calories, protein_g, carbs_g, fat_g, fiber_g, serving_size } = req.body;
  if (!name || calories === undefined) return res.status(400).json({ error: "Thiếu tên hoặc lượng calo" });
  const info = db
    .prepare(
      `INSERT INTO foods (name, category, calories, protein_g, carbs_g, fat_g, fiber_g, serving_size, created_by)
       VALUES (?,?,?,?,?,?,?,?,?)`
    )
    .run(name, category || null, calories, protein_g || 0, carbs_g || 0, fat_g || 0, fiber_g || 0, serving_size || "100g", req.user.id);
  logAudit(req.user.id, "ADMIN_CREATE_FOOD", "foods", info.lastInsertRowid, req.body);
  res.status(201).json({ food: db.prepare("SELECT * FROM foods WHERE id = ?").get(info.lastInsertRowid) });
});

router.put("/:id", authRequired, adminRequired, (req, res) => {
  const food = db.prepare("SELECT * FROM foods WHERE id = ?").get(req.params.id);
  if (!food) return res.status(404).json({ error: "Không tìm thấy thực phẩm" });
  const merged = { ...food, ...req.body };
  db.prepare(
    `UPDATE foods SET name=?, category=?, calories=?, protein_g=?, carbs_g=?, fat_g=?, fiber_g=?, serving_size=? WHERE id=?`
  ).run(merged.name, merged.category, merged.calories, merged.protein_g, merged.carbs_g, merged.fat_g, merged.fiber_g, merged.serving_size, food.id);
  logAudit(req.user.id, "ADMIN_UPDATE_FOOD", "foods", food.id, req.body);
  res.json({ food: db.prepare("SELECT * FROM foods WHERE id = ?").get(food.id) });
});

router.delete("/:id", authRequired, adminRequired, (req, res) => {
  const food = db.prepare("SELECT * FROM foods WHERE id = ?").get(req.params.id);
  if (!food) return res.status(404).json({ error: "Không tìm thấy thực phẩm" });
  db.prepare("DELETE FROM foods WHERE id = ?").run(food.id);
  logAudit(req.user.id, "ADMIN_DELETE_FOOD", "foods", food.id);
  res.json({ message: "Đã xóa thực phẩm" });
});

// FR19 - Quản lý món ăn yêu thích
router.get("/me/favorites", authRequired, (req, res) => {
  const rows = db
    .prepare(
      `SELECT f.*, fav.id as favorite_id FROM favorites fav
       JOIN foods f ON f.id = fav.food_id WHERE fav.user_id = ? ORDER BY fav.created_at DESC`
    )
    .all(req.user.id);
  res.json({ favorites: rows });
});

router.post("/me/favorites", authRequired, (req, res) => {
  const { food_id } = req.body;
  const food = db.prepare("SELECT * FROM foods WHERE id = ?").get(food_id);
  if (!food) return res.status(404).json({ error: "Không tìm thấy thực phẩm" });
  try {
    db.prepare("INSERT INTO favorites (user_id, food_id) VALUES (?,?)").run(req.user.id, food_id);
  } catch (e) {
    return res.status(409).json({ error: "Món ăn đã có trong danh sách yêu thích" });
  }
  res.status(201).json({ message: "Đã thêm vào yêu thích" });
});

router.delete("/me/favorites/:foodId", authRequired, (req, res) => {
  db.prepare("DELETE FROM favorites WHERE user_id = ? AND food_id = ?").run(req.user.id, req.params.foodId);
  res.json({ message: "Đã xóa khỏi yêu thích" });
});

module.exports = router;
