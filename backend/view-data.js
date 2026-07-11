// Chạy: node view-data.js [ten_bang]
// Không truyền tham số -> liệt kê toàn bộ bảng + số dòng mỗi bảng.
const { DatabaseSync } = require("node:sqlite");
const path = require("path");

const db = new DatabaseSync(path.join(__dirname, "data", "nutritrack.sqlite"));
const table = process.argv[2];

if (!table) {
  const tables = db.prepare("SELECT name FROM sqlite_master WHERE type='table' ORDER BY name").all();
  console.log("Các bảng hiện có:\n");
  tables.forEach((t) => {
    const count = db.prepare(`SELECT COUNT(*) c FROM "${t.name}"`).get().c;
    console.log(`- ${t.name} (${count} dòng)`);
  });
  console.log("\nXem chi tiết 1 bảng: node view-data.js <ten_bang>");
} else {
  const rows = db.prepare(`SELECT * FROM "${table}" LIMIT 50`).all();
  console.table(rows);
}
