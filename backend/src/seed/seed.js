const fs = require("fs");
const path = require("path");
const bcrypt = require("bcryptjs");
const { db, getUserByEmail, createAccount } = require("../db");
const { computeCalorieGoal } = require("../utils/calc");

function upsertUser({ name, email, password, role, age, gender, height_cm, weight_kg }) {
  const existing = getUserByEmail(email);
  if (existing) return existing.id;
  const hash = bcrypt.hashSync(password, 10);
  return createAccount({ name, email, password_hash: hash, role, age, gender, height_cm, weight_kg, activity_level: "moderate" });
}

function seed() {
  // ---- Foods ----
  const foodCount = db.prepare("SELECT COUNT(*) c FROM thuc_pham").get().c;
  if (foodCount === 0) {
    const foods = JSON.parse(fs.readFileSync(path.join(__dirname, "foods.json"), "utf-8"));
    const insert = db.prepare(
      `INSERT INTO thuc_pham (ten, danh_muc, calo, protein, carb, chat_beo, chat_xo, khau_phan)
       VALUES (@name,@category,@calories,@protein_g,@carbs_g,@fat_g,@fiber_g,@serving_size)`
    );
    db.exec("BEGIN");
    try {
      foods.forEach((r) => insert.run(r));
      db.exec("COMMIT");
    } catch (e) {
      db.exec("ROLLBACK");
      throw e;
    }
    console.log(`Seeded ${foods.length} foods`);
  }

  // ---- Demo accounts ----
  const adminId = upsertUser({
    name: "Quản trị viên",
    email: "admin@nutritrack.vn",
    password: "Admin@123",
    role: "admin",
    age: 30,
    gender: "male",
    height_cm: 170,
    weight_kg: 65,
  });

  const expertId = upsertUser({
    name: "BS. Nguyễn Thị Dinh Dưỡng",
    email: "expert@nutritrack.vn",
    password: "Expert@123",
    role: "expert",
    age: 35,
    gender: "female",
    height_cm: 160,
    weight_kg: 52,
  });

  const demoId = upsertUser({
    name: "Nguyễn Văn A",
    email: "demo@nutritrack.vn",
    password: "Demo@123",
    role: "user",
    age: 22,
    gender: "male",
    height_cm: 172,
    weight_kg: 68,
  });

  // demo goal + reminder + a bit of history for a lively demo
  const hasGoal = db.prepare("SELECT id FROM muc_tieu_suc_khoe WHERE tai_khoan_id = ?").get(demoId);
  if (!hasGoal) {
    const calc = computeCalorieGoal({
      age: 22,
      gender: "male",
      heightCm: 172,
      weightKg: 68,
      activityLevel: "moderate",
      goalType: "lose",
    });
    db.prepare(
      `INSERT INTO muc_tieu_suc_khoe (tai_khoan_id, loai_muc_tieu, can_nang_muc_tieu, ngay_muc_tieu, calo_muc_tieu, protein_muc_tieu, carb_muc_tieu, chat_beo_muc_tieu)
       VALUES (?,?,?,?,?,?,?,?)`
    ).run(demoId, "lose", 63, "2026-10-01", calc.calorie_target, calc.protein_g, calc.carbs_g, calc.fat_g);

    db.prepare(
      `INSERT OR IGNORE INTO nhac_nho_uong_nuoc (tai_khoan_id, bat, khoang_phut, gio_bat_dau, gio_ket_thuc) VALUES (?,1,120,'08:00','21:00')`
    ).run(demoId);

    const today = new Date();
    const insWeight = db.prepare(
      `INSERT OR IGNORE INTO can_nang (tai_khoan_id, ngay, gia_tri) VALUES (?,?,?)`
    );
    const insWater = db.prepare(
      `INSERT OR IGNORE INTO nuoc_uong (tai_khoan_id, ngay, so_ly) VALUES (?,?,?)`
    );
    for (let i = 13; i >= 0; i--) {
      const d = new Date(today);
      d.setDate(d.getDate() - i);
      const ds = d.toISOString().slice(0, 10);
      insWeight.run(demoId, ds, Math.round((69 - (13 - i) * 0.07) * 10) / 10);
      insWater.run(demoId, ds, 4 + (i % 5));
    }

    const todayStr = today.toISOString().slice(0, 10);
    const insBuaAn = db.prepare(`INSERT INTO bua_an (tai_khoan_id, ngay, loai_bua_an) VALUES (?,?,?)`);
    const buaAnId = insBuaAn.run(demoId, todayStr, "breakfast").lastInsertRowid;
    const insChiTiet = db.prepare(
      `INSERT INTO chi_tiet_bua_an (bua_an_id, thuc_pham_id, ten, so_luong, calo, protein, carb, chat_beo, chat_xo)
       VALUES (?,?,?,?,?,?,?,?,?)`
    );

    const foodRow = db.prepare("SELECT id, ten AS name, calo AS calories, protein AS protein_g, carb AS carbs_g, chat_beo AS fat_g, chat_xo AS fiber_g FROM thuc_pham WHERE ten = ?").get("Phở bò");
    insChiTiet.run(buaAnId, foodRow.id, foodRow.name, 1, foodRow.calories, foodRow.protein_g, foodRow.carbs_g, foodRow.fat_g, foodRow.fiber_g);

    const eggRow = db.prepare("SELECT id, ten AS name, calo AS calories, protein AS protein_g, carb AS carbs_g, chat_beo AS fat_g, chat_xo AS fiber_g FROM thuc_pham WHERE ten = ?").get("Trứng gà luộc");
    insChiTiet.run(buaAnId, eggRow.id, eggRow.name, 2, eggRow.calories * 2, eggRow.protein_g * 2, eggRow.carbs_g * 2, eggRow.fat_g * 2, eggRow.fiber_g * 2);

    db.prepare(
      `INSERT INTO thong_bao (tieu_de, noi_dung, nguoi_nhan_id, loai, nguoi_gui) VALUES (?,?,?,?,?)`
    ).run("Chào mừng đến với NutriTrack!", "Hãy cập nhật hồ sơ và thiết lập mục tiêu sức khỏe để bắt đầu theo dõi dinh dưỡng.", null, "system", adminId);

    console.log("Seeded demo user data (goal, weight/water history, meals, notification)");
  }

  console.log("--- Tài khoản demo ---");
  console.log("Admin:  admin@nutritrack.vn  / Admin@123");
  console.log("Expert: expert@nutritrack.vn / Expert@123");
  console.log("User:   demo@nutritrack.vn   / Demo@123");
}

seed();
module.exports = { seed };
