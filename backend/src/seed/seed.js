const fs = require("fs");
const path = require("path");
const bcrypt = require("bcryptjs");
const { db } = require("../db");
const { computeCalorieGoal } = require("../utils/calc");

function upsertUser({ name, email, password, role, age, gender, height_cm, weight_kg }) {
  const existing = db.prepare("SELECT id FROM users WHERE email = ?").get(email);
  if (existing) return existing.id;
  const hash = bcrypt.hashSync(password, 10);
  const info = db
    .prepare(
      `INSERT INTO users (name, email, password_hash, role, age, gender, height_cm, weight_kg)
       VALUES (?,?,?,?,?,?,?,?)`
    )
    .run(name, email, hash, role, age, gender, height_cm, weight_kg);
  return info.lastInsertRowid;
}

function seed() {
  // ---- Foods ----
  const foodCount = db.prepare("SELECT COUNT(*) c FROM foods").get().c;
  if (foodCount === 0) {
    const foods = JSON.parse(fs.readFileSync(path.join(__dirname, "foods.json"), "utf-8"));
    const insert = db.prepare(
      `INSERT INTO foods (name, category, calories, protein_g, carbs_g, fat_g, fiber_g, serving_size)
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
  const hasGoal = db.prepare("SELECT id FROM goals WHERE user_id = ?").get(demoId);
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
      `INSERT INTO goals (user_id, goal_type, target_weight_kg, target_date, daily_calorie_target, protein_target_g, carbs_target_g, fat_target_g)
       VALUES (?,?,?,?,?,?,?,?)`
    ).run(demoId, "lose", 63, "2026-10-01", calc.calorie_target, calc.protein_g, calc.carbs_g, calc.fat_g);

    db.prepare(
      `INSERT OR IGNORE INTO water_reminders (user_id, enabled, interval_minutes, start_time, end_time) VALUES (?,1,120,'08:00','21:00')`
    ).run(demoId);

    const today = new Date();
    const insWeight = db.prepare(
      `INSERT OR IGNORE INTO weight_logs (user_id, date, weight_kg) VALUES (?,?,?)`
    );
    const insWater = db.prepare(
      `INSERT OR IGNORE INTO water_logs (user_id, date, glasses) VALUES (?,?,?)`
    );
    for (let i = 13; i >= 0; i--) {
      const d = new Date(today);
      d.setDate(d.getDate() - i);
      const ds = d.toISOString().slice(0, 10);
      insWeight.run(demoId, ds, Math.round((69 - (13 - i) * 0.07) * 10) / 10);
      insWater.run(demoId, ds, 4 + (i % 5));
    }

    const foodRow = db.prepare("SELECT * FROM foods WHERE name = ?").get("Phở bò");
    const insMeal = db.prepare(
      `INSERT INTO meal_entries (user_id, food_id, date, meal_type, name, portion, calories, protein_g, carbs_g, fat_g, fiber_g)
       VALUES (?,?,?,?,?,?,?,?,?,?,?)`
    );
    const todayStr = today.toISOString().slice(0, 10);
    insMeal.run(demoId, foodRow.id, todayStr, "breakfast", foodRow.name, 1, foodRow.calories, foodRow.protein_g, foodRow.carbs_g, foodRow.fat_g, foodRow.fiber_g);

    const eggRow = db.prepare("SELECT * FROM foods WHERE name = ?").get("Trứng gà luộc");
    insMeal.run(demoId, eggRow.id, todayStr, "breakfast", eggRow.name, 2, eggRow.calories * 2, eggRow.protein_g * 2, eggRow.carbs_g * 2, eggRow.fat_g * 2, eggRow.fiber_g * 2);

    db.prepare(
      `INSERT INTO notifications (title, message, target_user_id, category, created_by) VALUES (?,?,?,?,?)`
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
