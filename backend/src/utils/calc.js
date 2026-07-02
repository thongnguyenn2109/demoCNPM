/** FR06 - BMI calculation & classification */
function computeBmi(heightCm, weightKg) {
  if (!heightCm || !weightKg || heightCm <= 0 || weightKg <= 0) return null;
  const h = heightCm / 100;
  const bmi = weightKg / (h * h);
  let category = "Bình thường";
  if (bmi < 18.5) category = "Thiếu cân";
  else if (bmi < 23) category = "Bình thường";
  else if (bmi < 25) category = "Thừa cân";
  else if (bmi < 30) category = "Béo phì độ I";
  else category = "Béo phì độ II trở lên";
  return { bmi: Math.round(bmi * 10) / 10, category };
}

const ACTIVITY_FACTORS = {
  sedentary: 1.2,
  light: 1.375,
  moderate: 1.55,
  active: 1.725,
  very_active: 1.9,
};

/** FR07 - Daily calorie recommendation (Mifflin-St Jeor) + goal adjustment */
function computeCalorieGoal({ age, gender, heightCm, weightKg, activityLevel, goalType }) {
  if (!age || !gender || !heightCm || !weightKg) return null;
  let bmr;
  if (gender === "male") {
    bmr = 10 * weightKg + 6.25 * heightCm - 5 * age + 5;
  } else {
    bmr = 10 * weightKg + 6.25 * heightCm - 5 * age - 161;
  }
  const factor = ACTIVITY_FACTORS[activityLevel] || ACTIVITY_FACTORS.moderate;
  let tdee = bmr * factor;

  let target = tdee;
  if (goalType === "lose") target = tdee - 500;
  else if (goalType === "gain") target = tdee + 400;
  else if (goalType === "maintain") target = tdee;
  else if (goalType === "improve") target = tdee - 150;

  target = Math.max(1200, Math.round(target));

  const protein_g = Math.round((target * 0.3) / 4);
  const carbs_g = Math.round((target * 0.45) / 4);
  const fat_g = Math.round((target * 0.25) / 9);

  return { calorie_target: target, protein_g, carbs_g, fat_g, bmr: Math.round(bmr), tdee: Math.round(tdee) };
}

function todayStr() {
  return new Date().toISOString().slice(0, 10);
}

module.exports = { computeBmi, computeCalorieGoal, todayStr, ACTIVITY_FACTORS };
