const path = require("path");
const fs = require("fs");
const { DatabaseSync } = require("node:sqlite"); // SQLite dựng sẵn trong Node.js (>=22.5) - không cần biên dịch native

const DATA_DIR = path.join(__dirname, "..", "data");
if (!fs.existsSync(DATA_DIR)) fs.mkdirSync(DATA_DIR, { recursive: true });
const DB_PATH = path.join(DATA_DIR, "nutritrack.sqlite");

const db = new DatabaseSync(DB_PATH);
// Không dùng journal_mode = WAL vì một số ổ đĩa mạng / thư mục đồng bộ (OneDrive...) trên Windows
// không hỗ trợ tốt cơ chế khóa file mà WAL cần, dễ gây lỗi "disk I/O error". Chế độ mặc định an toàn hơn.
db.exec("PRAGMA foreign_keys = ON");

db.exec(`
CREATE TABLE IF NOT EXISTS tai_khoan (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  email TEXT UNIQUE,
  so_dien_thoai TEXT UNIQUE,
  mat_khau_hash TEXT NOT NULL,
  vai_tro TEXT NOT NULL DEFAULT 'user',
  bi_khoa INTEGER NOT NULL DEFAULT 0,
  ma_otp_dat_lai TEXT,
  han_otp_dat_lai INTEGER,
  ngay_tao TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS nguoi_dung (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  tai_khoan_id INTEGER NOT NULL UNIQUE REFERENCES tai_khoan(id) ON DELETE CASCADE,
  ho_ten TEXT NOT NULL,
  ngay_tao TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS ho_so_suc_khoe (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  nguoi_dung_id INTEGER NOT NULL UNIQUE REFERENCES nguoi_dung(id) ON DELETE CASCADE,
  tuoi INTEGER,
  gioi_tinh TEXT,
  chieu_cao REAL,
  can_nang_hien_tai REAL,
  muc_van_dong TEXT DEFAULT 'moderate'
);

CREATE TABLE IF NOT EXISTS muc_tieu_suc_khoe (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  tai_khoan_id INTEGER NOT NULL REFERENCES tai_khoan(id) ON DELETE CASCADE,
  loai_muc_tieu TEXT NOT NULL,
  can_nang_muc_tieu REAL,
  ngay_muc_tieu TEXT,
  calo_muc_tieu INTEGER,
  protein_muc_tieu INTEGER,
  carb_muc_tieu INTEGER,
  chat_beo_muc_tieu INTEGER,
  so_ly_nuoc_muc_tieu INTEGER DEFAULT 8,
  ngay_tao TEXT NOT NULL DEFAULT (datetime('now')),
  ngay_cap_nhat TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS thuc_pham (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  ten TEXT NOT NULL,
  danh_muc TEXT,
  calo REAL NOT NULL,
  protein REAL NOT NULL DEFAULT 0,
  carb REAL NOT NULL DEFAULT 0,
  chat_beo REAL NOT NULL DEFAULT 0,
  chat_xo REAL NOT NULL DEFAULT 0,
  khau_phan TEXT DEFAULT '100g',
  nguoi_tao INTEGER REFERENCES tai_khoan(id),
  ngay_tao TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS bua_an (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  tai_khoan_id INTEGER NOT NULL REFERENCES tai_khoan(id) ON DELETE CASCADE,
  ngay TEXT NOT NULL,
  loai_bua_an TEXT NOT NULL,
  ngay_tao TEXT NOT NULL DEFAULT (datetime('now')),
  UNIQUE(tai_khoan_id, ngay, loai_bua_an)
);

CREATE TABLE IF NOT EXISTS chi_tiet_bua_an (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  bua_an_id INTEGER NOT NULL REFERENCES bua_an(id) ON DELETE CASCADE,
  thuc_pham_id INTEGER REFERENCES thuc_pham(id),
  ten TEXT NOT NULL,
  so_luong REAL NOT NULL DEFAULT 1,
  calo REAL NOT NULL,
  protein REAL NOT NULL DEFAULT 0,
  carb REAL NOT NULL DEFAULT 0,
  chat_beo REAL NOT NULL DEFAULT 0,
  chat_xo REAL NOT NULL DEFAULT 0,
  ngay_tao TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS nuoc_uong (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  tai_khoan_id INTEGER NOT NULL REFERENCES tai_khoan(id) ON DELETE CASCADE,
  ngay TEXT NOT NULL,
  so_ly INTEGER NOT NULL DEFAULT 0,
  ngay_cap_nhat TEXT NOT NULL DEFAULT (datetime('now')),
  UNIQUE(tai_khoan_id, ngay)
);

CREATE TABLE IF NOT EXISTS nhac_nho_uong_nuoc (
  tai_khoan_id INTEGER PRIMARY KEY REFERENCES tai_khoan(id) ON DELETE CASCADE,
  bat INTEGER NOT NULL DEFAULT 1,
  khoang_phut INTEGER NOT NULL DEFAULT 120,
  gio_bat_dau TEXT NOT NULL DEFAULT '08:00',
  gio_ket_thuc TEXT NOT NULL DEFAULT '21:00'
);

CREATE TABLE IF NOT EXISTS can_nang (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  tai_khoan_id INTEGER NOT NULL REFERENCES tai_khoan(id) ON DELETE CASCADE,
  ngay TEXT NOT NULL,
  gia_tri REAL NOT NULL,
  ghi_chu TEXT,
  ngay_tao TEXT NOT NULL DEFAULT (datetime('now')),
  UNIQUE(tai_khoan_id, ngay)
);

CREATE TABLE IF NOT EXISTS mon_an_yeu_thich (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  tai_khoan_id INTEGER NOT NULL REFERENCES tai_khoan(id) ON DELETE CASCADE,
  thuc_pham_id INTEGER NOT NULL REFERENCES thuc_pham(id) ON DELETE CASCADE,
  ngay_them TEXT NOT NULL DEFAULT (datetime('now')),
  UNIQUE(tai_khoan_id, thuc_pham_id)
);

CREATE TABLE IF NOT EXISTS thong_bao (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  tieu_de TEXT NOT NULL,
  noi_dung TEXT NOT NULL,
  nguoi_nhan_id INTEGER REFERENCES tai_khoan(id),
  loai TEXT DEFAULT 'system',
  nguoi_gui INTEGER REFERENCES tai_khoan(id),
  ngay_tao TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS tu_van_dinh_duong (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  chu_de_tai_khoan_id INTEGER NOT NULL REFERENCES tai_khoan(id) ON DELETE CASCADE,
  nguoi_gui_id INTEGER NOT NULL REFERENCES tai_khoan(id),
  vai_tro_nguoi_gui TEXT NOT NULL,
  noi_dung TEXT NOT NULL,
  du_lieu_dinh_kem TEXT,
  trang_thai TEXT NOT NULL DEFAULT 'pending',
  ngay_tao TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS nhat_ky_he_thong (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  tai_khoan_id INTEGER,
  hanh_dong TEXT NOT NULL,
  doi_tuong TEXT,
  ma_doi_tuong INTEGER,
  chi_tiet TEXT,
  ngay_tao TEXT NOT NULL DEFAULT (datetime('now'))
);
`);

function logAudit(userId, action, entity, entityId, detail) {
  db.prepare(
    `INSERT INTO nhat_ky_he_thong (tai_khoan_id, hanh_dong, doi_tuong, ma_doi_tuong, chi_tiet) VALUES (?,?,?,?,?)`
  ).run(userId || null, action, entity || null, entityId || null, detail ? JSON.stringify(detail) : null);
}

// ---- Truy vấn dùng chung, alias cột tiếng Việt về đúng tên field JSON tiếng Anh
// mà app Android đang mong đợi (xem android/.../data/model/Models.kt). ----

const USER_JOIN = `FROM tai_khoan tk
  JOIN nguoi_dung nd ON nd.tai_khoan_id = tk.id
  LEFT JOIN ho_so_suc_khoe hs ON hs.nguoi_dung_id = nd.id`;

const USER_SELECT = `SELECT tk.id AS id, nd.ho_ten AS name, tk.email AS email, tk.so_dien_thoai AS phone,
  tk.vai_tro AS role, hs.tuoi AS age, hs.gioi_tinh AS gender, hs.chieu_cao AS height_cm,
  hs.can_nang_hien_tai AS weight_kg, hs.muc_van_dong AS activity_level,
  tk.bi_khoa AS locked, tk.ngay_tao AS created_at,
  tk.mat_khau_hash AS password_hash, tk.ma_otp_dat_lai AS reset_otp, tk.han_otp_dat_lai AS reset_otp_expires
  ${USER_JOIN}`;

const GOAL_SELECT = `SELECT id, tai_khoan_id AS user_id, loai_muc_tieu AS goal_type, can_nang_muc_tieu AS target_weight_kg,
  ngay_muc_tieu AS target_date, calo_muc_tieu AS daily_calorie_target, protein_muc_tieu AS protein_target_g,
  carb_muc_tieu AS carbs_target_g, chat_beo_muc_tieu AS fat_target_g, so_ly_nuoc_muc_tieu AS water_target_glasses,
  ngay_tao AS created_at, ngay_cap_nhat AS updated_at FROM muc_tieu_suc_khoe`;

const FOOD_SELECT = `SELECT id, ten AS name, danh_muc AS category, calo AS calories, protein AS protein_g,
  carb AS carbs_g, chat_beo AS fat_g, chat_xo AS fiber_g, khau_phan AS serving_size,
  nguoi_tao AS created_by, ngay_tao AS created_at FROM thuc_pham`;

const MEAL_DETAIL_SELECT = `SELECT ct.id AS id, ba.tai_khoan_id AS user_id, ct.thuc_pham_id AS food_id, ba.ngay AS date,
  ba.loai_bua_an AS meal_type, ct.ten AS name, ct.so_luong AS portion, ct.calo AS calories,
  ct.protein AS protein_g, ct.carb AS carbs_g, ct.chat_beo AS fat_g, ct.chat_xo AS fiber_g, ct.ngay_tao AS created_at
  FROM chi_tiet_bua_an ct JOIN bua_an ba ON ba.id = ct.bua_an_id`;

const WATER_LOG_SELECT = `SELECT id, tai_khoan_id AS user_id, ngay AS date, so_ly AS glasses, ngay_cap_nhat AS updated_at FROM nuoc_uong`;

const WATER_REMINDER_SELECT = `SELECT tai_khoan_id AS user_id, bat AS enabled, khoang_phut AS interval_minutes,
  gio_bat_dau AS start_time, gio_ket_thuc AS end_time FROM nhac_nho_uong_nuoc`;

const WEIGHT_LOG_SELECT = `SELECT id, tai_khoan_id AS user_id, ngay AS date, gia_tri AS weight_kg, ghi_chu AS note,
  ngay_tao AS created_at FROM can_nang`;

const FAVORITE_SELECT = `SELECT tp.id AS id, tp.ten AS name, tp.danh_muc AS category, tp.calo AS calories,
  tp.protein AS protein_g, tp.carb AS carbs_g, tp.chat_beo AS fat_g, tp.chat_xo AS fiber_g,
  tp.khau_phan AS serving_size, may.tai_khoan_id AS user_id, may.id AS favorite_id
  FROM mon_an_yeu_thich may JOIN thuc_pham tp ON tp.id = may.thuc_pham_id`;

const NOTIFICATION_SELECT = `SELECT id, tieu_de AS title, noi_dung AS message, nguoi_nhan_id AS target_user_id,
  loai AS category, nguoi_gui AS created_by, ngay_tao AS created_at FROM thong_bao`;

const CONSULT_SELECT = `SELECT id, chu_de_tai_khoan_id AS thread_user_id, nguoi_gui_id AS sender_id,
  vai_tro_nguoi_gui AS sender_role, noi_dung AS message, du_lieu_dinh_kem AS shared_snapshot,
  trang_thai AS status, ngay_tao AS created_at FROM tu_van_dinh_duong`;

const AUDIT_SELECT = `SELECT id, tai_khoan_id AS user_id, hanh_dong AS action, doi_tuong AS entity,
  ma_doi_tuong AS entity_id, chi_tiet AS detail, ngay_tao AS created_at FROM nhat_ky_he_thong`;

function getUserById(id) {
  return db.prepare(`${USER_SELECT} WHERE tk.id = ?`).get(id);
}
function getUserByEmail(email) {
  return db.prepare(`${USER_SELECT} WHERE tk.email = ?`).get(email);
}
function getUserByPhone(phone) {
  return db.prepare(`${USER_SELECT} WHERE tk.so_dien_thoai = ?`).get(phone);
}
function getAllUsers() {
  return db.prepare(`${USER_SELECT} ORDER BY tk.ngay_tao DESC`).all();
}

/** Tạo tài khoản mới: ghi vào tai_khoan + nguoi_dung + ho_so_suc_khoe trong 1 transaction, trả về id (= tai_khoan.id). */
function createAccount({ name, email, phone, password_hash, role, age, gender, height_cm, weight_kg, activity_level }) {
  let tkId;
  db.exec("BEGIN");
  try {
    const tk = db
      .prepare(`INSERT INTO tai_khoan (email, so_dien_thoai, mat_khau_hash, vai_tro) VALUES (?,?,?,?)`)
      .run(email || null, phone || null, password_hash, role || "user");
    tkId = tk.lastInsertRowid;
    const nd = db.prepare(`INSERT INTO nguoi_dung (tai_khoan_id, ho_ten) VALUES (?,?)`).run(tkId, name);
    db.prepare(
      `INSERT INTO ho_so_suc_khoe (nguoi_dung_id, tuoi, gioi_tinh, chieu_cao, can_nang_hien_tai, muc_van_dong) VALUES (?,?,?,?,?,?)`
    ).run(nd.lastInsertRowid, age ?? null, gender ?? null, height_cm ?? null, weight_kg ?? null, activity_level || "moderate");
    db.exec("COMMIT");
  } catch (e) {
    db.exec("ROLLBACK");
    throw e;
  }
  return tkId;
}

module.exports = {
  db,
  logAudit,
  USER_SELECT,
  GOAL_SELECT,
  FOOD_SELECT,
  MEAL_DETAIL_SELECT,
  WATER_LOG_SELECT,
  WATER_REMINDER_SELECT,
  WEIGHT_LOG_SELECT,
  FAVORITE_SELECT,
  NOTIFICATION_SELECT,
  CONSULT_SELECT,
  AUDIT_SELECT,
  getUserById,
  getUserByEmail,
  getUserByPhone,
  getAllUsers,
  createAccount,
};
