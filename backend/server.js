const express = require("express");
const cors = require("cors");
const morgan = require("morgan");

require("./src/seed/seed"); // ensures DB schema + demo data exist on boot

const authRoutes = require("./src/routes/auth");
const userRoutes = require("./src/routes/users");
const foodRoutes = require("./src/routes/foods");
const diaryRoutes = require("./src/routes/diary");
const waterRoutes = require("./src/routes/water");
const weightRoutes = require("./src/routes/weight");
const reportRoutes = require("./src/routes/reports");
const consultRoutes = require("./src/routes/consult");
const adminRoutes = require("./src/routes/admin");
const notificationRoutes = require("./src/routes/notifications");

const app = express();
app.use(cors());
app.use(express.json());
app.use(morgan("dev"));

app.get("/api/health", (req, res) => res.json({ ok: true, service: "nutritrack-backend" }));

app.use("/api/auth", authRoutes);
app.use("/api/users", userRoutes);
app.use("/api/foods", foodRoutes);
app.use("/api/diary", diaryRoutes);
app.use("/api/water", waterRoutes);
app.use("/api/weight", weightRoutes);
app.use("/api/reports", reportRoutes);
app.use("/api/consult", consultRoutes);
app.use("/api/admin", adminRoutes);
app.use("/api/notifications", notificationRoutes);

app.use((req, res) => res.status(404).json({ error: "Không tìm thấy endpoint" }));
// eslint-disable-next-line no-unused-vars
app.use((err, req, res, next) => {
  console.error(err);
  res.status(500).json({ error: "Lỗi máy chủ", detail: err.message });
});

const PORT = process.env.PORT || 4000;
app.listen(PORT, () => {
  console.log(`NutriTrack backend đang chạy tại http://localhost:${PORT}`);
});
