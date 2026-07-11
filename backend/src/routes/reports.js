const express = require("express");
const PDFDocument = require("pdfkit");
const ExcelJS = require("exceljs");
const { db, FOOD_SELECT, MEAL_DETAIL_SELECT, WATER_LOG_SELECT, WEIGHT_LOG_SELECT, GOAL_SELECT } = require("../db");
const { authRequired } = require("../middleware/auth");
const { todayStr } = require("../utils/calc");

const router = express.Router();

function rangeDates(range, dateStr) {
  const end = dateStr ? new Date(dateStr) : new Date();
  const start = new Date(end);
  if (range === "week") start.setDate(start.getDate() - 6);
  else if (range === "month") start.setDate(start.getDate() - 29);
  else start.setDate(start.getDate()); // day
  return { start: start.toISOString().slice(0, 10), end: end.toISOString().slice(0, 10) };
}

function buildReport(userId, range, dateStr) {
  const { start, end } = rangeDates(range, dateStr);
  const meals = db
    .prepare(`${MEAL_DETAIL_SELECT} WHERE ba.tai_khoan_id = ? AND ba.ngay BETWEEN ? AND ? ORDER BY ba.ngay`)
    .all(userId, start, end);
  const water = db
    .prepare(`${WATER_LOG_SELECT} WHERE tai_khoan_id = ? AND ngay BETWEEN ? AND ? ORDER BY ngay`)
    .all(userId, start, end);
  const weight = db
    .prepare(`${WEIGHT_LOG_SELECT} WHERE tai_khoan_id = ? AND ngay BETWEEN ? AND ? ORDER BY ngay`)
    .all(userId, start, end);

  const byDate = {};
  meals.forEach((m) => {
    byDate[m.date] = byDate[m.date] || { calories: 0, protein_g: 0, carbs_g: 0, fat_g: 0, fiber_g: 0 };
    byDate[m.date].calories += m.calories;
    byDate[m.date].protein_g += m.protein_g;
    byDate[m.date].carbs_g += m.carbs_g;
    byDate[m.date].fat_g += m.fat_g;
    byDate[m.date].fiber_g += m.fiber_g;
  });

  const totals = Object.values(byDate).reduce(
    (acc, d) => {
      acc.calories += d.calories;
      acc.protein_g += d.protein_g;
      acc.carbs_g += d.carbs_g;
      acc.fat_g += d.fat_g;
      acc.fiber_g += d.fiber_g;
      return acc;
    },
    { calories: 0, protein_g: 0, carbs_g: 0, fat_g: 0, fiber_g: 0 }
  );
  const dayCount = Object.keys(byDate).length || 1;
  const avg = Object.fromEntries(Object.entries(totals).map(([k, v]) => [k, Math.round((v / dayCount) * 10) / 10]));
  Object.keys(totals).forEach((k) => (totals[k] = Math.round(totals[k] * 10) / 10));

  const totalWaterGlasses = water.reduce((s, w) => s + w.glasses, 0);

  return {
    range,
    start,
    end,
    days_with_data: Object.keys(byDate).length,
    daily_breakdown: Object.entries(byDate).map(([date, v]) => ({ date, ...v })),
    totals,
    daily_average: avg,
    water_total_glasses: totalWaterGlasses,
    weight_history: weight,
  };
}

// FR20 - Xem báo cáo dinh dưỡng theo ngày/tuần/tháng
router.get("/", authRequired, (req, res) => {
  const range = ["day", "week", "month"].includes(req.query.range) ? req.query.range : "week";
  const report = buildReport(req.user.id, range, req.query.date);
  if (report.days_with_data === 0) {
    return res.json({ ...report, message: "Chưa có dữ liệu trong khoảng thời gian này" });
  }
  res.json(report);
});

// FR21 - Xuất báo cáo PDF/Excel
router.get("/export", authRequired, async (req, res) => {
  const range = ["day", "week", "month"].includes(req.query.range) ? req.query.range : "week";
  const format = req.query.format === "excel" ? "excel" : "pdf";
  const report = buildReport(req.user.id, range, req.query.date);

  if (format === "excel") {
    const wb = new ExcelJS.Workbook();
    const sheet = wb.addWorksheet("Báo cáo dinh dưỡng");
    sheet.addRow(["NutriTrack - Báo cáo dinh dưỡng"]);
    sheet.addRow([`Khoảng thời gian: ${report.start} -> ${report.end}`]);
    sheet.addRow([]);
    sheet.addRow(["Ngày", "Calo", "Protein (g)", "Carbs (g)", "Fat (g)", "Fiber (g)"]);
    report.daily_breakdown.forEach((d) =>
      sheet.addRow([d.date, Math.round(d.calories), Math.round(d.protein_g), Math.round(d.carbs_g), Math.round(d.fat_g), Math.round(d.fiber_g)])
    );
    sheet.addRow([]);
    sheet.addRow(["Tổng cộng", report.totals.calories, report.totals.protein_g, report.totals.carbs_g, report.totals.fat_g, report.totals.fiber_g]);
    sheet.addRow(["Trung bình/ngày", report.daily_average.calories, report.daily_average.protein_g, report.daily_average.carbs_g, report.daily_average.fat_g, report.daily_average.fiber_g]);
    sheet.getRow(1).font = { bold: true, size: 14 };
    sheet.getRow(4).font = { bold: true };
    sheet.columns.forEach((c) => (c.width = 18));

    res.setHeader("Content-Type", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
    res.setHeader("Content-Disposition", `attachment; filename=nutritrack-report-${report.start}-${report.end}.xlsx`);
    await wb.xlsx.write(res);
    return res.end();
  }

  // PDF
  const doc = new PDFDocument({ margin: 40 });
  res.setHeader("Content-Type", "application/pdf");
  res.setHeader("Content-Disposition", `attachment; filename=nutritrack-report-${report.start}-${report.end}.pdf`);
  doc.pipe(res);

  doc.fontSize(18).text("NutriTrack - Báo cáo dinh dưỡng", { align: "center" });
  doc.moveDown();
  doc.fontSize(11).text(`Người dùng: ${req.user.name}`);
  doc.text(`Khoảng thời gian: ${report.start} → ${report.end} (${range})`);
  doc.moveDown();

  doc.fontSize(13).text("Tổng quan", { underline: true });
  doc.fontSize(11).text(`Tổng calo: ${Math.round(report.totals.calories)} kcal`);
  doc.text(`Protein: ${Math.round(report.totals.protein_g)} g | Carbs: ${Math.round(report.totals.carbs_g)} g | Fat: ${Math.round(report.totals.fat_g)} g | Fiber: ${Math.round(report.totals.fiber_g)} g`);
  doc.text(`Trung bình/ngày: ${Math.round(report.daily_average.calories)} kcal`);
  doc.text(`Tổng nước uống: ${report.water_total_glasses} ly`);
  doc.moveDown();

  doc.fontSize(13).text("Chi tiết theo ngày", { underline: true });
  report.daily_breakdown.forEach((d) => {
    doc.fontSize(10).text(`${d.date}: ${Math.round(d.calories)} kcal | P ${Math.round(d.protein_g)}g | C ${Math.round(d.carbs_g)}g | F ${Math.round(d.fat_g)}g`);
  });

  doc.end();
});

// FR18 - Gợi ý thực đơn
router.get("/menu-suggestion", authRequired, (req, res) => {
  const goal = db.prepare(`${GOAL_SELECT} WHERE tai_khoan_id = ?`).get(req.user.id);
  if (!goal || !goal.daily_calorie_target) {
    return res.status(400).json({ error: "Vui lòng thiết lập mục tiêu sức khỏe trước để nhận gợi ý thực đơn" });
  }
  const d = req.query.date || todayStr();
  const summary = db
    .prepare(
      `SELECT SUM(ct.calo) c FROM chi_tiet_bua_an ct JOIN bua_an ba ON ba.id = ct.bua_an_id WHERE ba.tai_khoan_id = ? AND ba.ngay = ?`
    )
    .get(req.user.id, d);
  const eaten = summary.c || 0;
  const remaining = Math.max(0, goal.daily_calorie_target - eaten);

  const foods = db.prepare(`${FOOD_SELECT} ORDER BY RANDOM()`).all();
  const suggestion = { breakfast: [], lunch: [], dinner: [], snack: [] };
  const buckets = [
    { key: "breakfast", budget: remaining * 0.25 },
    { key: "lunch", budget: remaining * 0.35 },
    { key: "dinner", budget: remaining * 0.3 },
    { key: "snack", budget: remaining * 0.1 },
  ];
  buckets.forEach((b) => {
    let used = 0;
    for (const f of foods) {
      if (used >= b.budget) break;
      if (f.calories <= b.budget - used + 40) {
        suggestion[b.key].push(f);
        used += f.calories;
      }
    }
  });

  res.json({ date: d, remaining_calories: Math.round(remaining), goal_type: goal.goal_type, suggestion });
});

module.exports = router;
