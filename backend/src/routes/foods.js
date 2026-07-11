const express = require("express");
const { db, logAudit, FOOD_SELECT, FAVORITE_SELECT } = require("../db");
const { authRequired, adminRequired } = require("../middleware/auth");

const router = express.Router();

// FR09 - Tìm kiếm thực phẩm
router.get("/", authRequired, (req, res) => {
  const q = (req.query.q || "").trim();
  let rows;
  if (!q) {
    rows = db.prepare(`${FOOD_SELECT} ORDER BY ten LIMIT 100`).all();
  } else {
    rows = db
      .prepare(`${FOOD_SELECT} WHERE ten LIKE ? OR danh_muc LIKE ? ORDER BY ten LIMIT 50`)
      .all(`%${q}%`, `%${q}%`);
  }
  res.json({ foods: rows, count: rows.length });
});

router.get("/:id", authRequired, (req, res) => {
  const food = db.prepare(`${FOOD_SELECT} WHERE id = ?`).get(req.params.id);
  if (!food) return res.status(404).json({ error: "Không tìm thấy thực phẩm" });
  res.json({ food });
});

// FR23 - Quản lý cơ sở dữ liệu thực phẩm (admin)
router.post("/", authRequired, adminRequired, (req, res) => {
  const { name, category, calories, protein_g, carbs_g, fat_g, fiber_g, serving_size } = req.body;
  if (!name || calories === undefined) return res.status(400).json({ error: "Thiếu tên hoặc lượng calo" });
  const info = db
    .prepare(
      `INSERT INTO thuc_pham (ten, danh_muc, calo, protein, carb, chat_beo, chat_xo, khau_phan, nguoi_tao)
       VALUES (?,?,?,?,?,?,?,?,?)`
    )
    .run(name, category || null, calories, protein_g || 0, carbs_g || 0, fat_g || 0, fiber_g || 0, serving_size || "100g", req.user.id);
  logAudit(req.user.id, "ADMIN_CREATE_FOOD", "thuc_pham", info.lastInsertRowid, req.body);
  res.status(201).json({ food: db.prepare(`${FOOD_SELECT} WHERE id = ?`).get(info.lastInsertRowid) });
});

router.put("/:id", authRequired, adminRequired, (req, res) => {
  const food = db.prepare(`${FOOD_SELECT} WHERE id = ?`).get(req.params.id);
  if (!food) return res.status(404).json({ error: "Không tìm thấy thực phẩm" });
  const merged = { ...food, ...req.body };
  db.prepare(
    `UPDATE thuc_pham SET ten=?, danh_muc=?, calo=?, protein=?, carb=?, chat_beo=?, chat_xo=?, khau_phan=? WHERE id=?`
  ).run(merged.name, merged.category, merged.calories, merged.protein_g, merged.carbs_g, merged.fat_g, merged.fiber_g, merged.serving_size, food.id);
  logAudit(req.user.id, "ADMIN_UPDATE_FOOD", "thuc_pham", food.id, req.body);
  res.json({ food: db.prepare(`${FOOD_SELECT} WHERE id = ?`).get(food.id) });
});

router.delete("/:id", authRequired, adminRequired, (req, res) => {
  const food = db.prepare(`${FOOD_SELECT} WHERE id = ?`).get(req.params.id);
  if (!food) return res.status(404).json({ error: "Không tìm thấy thực phẩm" });
  db.prepare("DELETE FROM thuc_pham WHERE id = ?").run(food.id);
  logAudit(req.user.id, "ADMIN_DELETE_FOOD", "thuc_pham", food.id);
  res.json({ message: "Đã xóa thực phẩm" });
});

// FR19 - Quản lý món ăn yêu thích
router.get("/me/favorites", authRequired, (req, res) => {
  const rows = db
    .prepare(`${FAVORITE_SELECT} WHERE may.tai_khoan_id = ? ORDER BY may.ngay_them DESC`)
    .all(req.user.id);
  res.json({ favorites: rows });
});

router.post("/me/favorites", authRequired, (req, res) => {
  const { food_id } = req.body;
  const food = db.prepare(`${FOOD_SELECT} WHERE id = ?`).get(food_id);
  if (!food) return res.status(404).json({ error: "Không tìm thấy thực phẩm" });
  try {
    db.prepare("INSERT INTO mon_an_yeu_thich (tai_khoan_id, thuc_pham_id) VALUES (?,?)").run(req.user.id, food_id);
  } catch (e) {
    return res.status(409).json({ error: "Món ăn đã có trong danh sách yêu thích" });
  }
  res.status(201).json({ message: "Đã thêm vào yêu thích" });
});

router.delete("/me/favorites/:foodId", authRequired, (req, res) => {
  db.prepare("DELETE FROM mon_an_yeu_thich WHERE tai_khoan_id = ? AND thuc_pham_id = ?").run(req.user.id, req.params.foodId);
  res.json({ message: "Đã xóa khỏi yêu thích" });
});

module.exports = router;
