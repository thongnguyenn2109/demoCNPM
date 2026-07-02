# NutriTrack — Ứng dụng theo dõi dinh dưỡng (Đồ án CNPM - Nhóm 11)

Dự án đầy đủ gồm **backend thật** (Node.js + Express + SQLite) và **ứng dụng Android thật** (Kotlin + Jetpack Compose, mở bằng Android Studio), hiện thực toàn bộ 25 chức năng (FR01–FR25) trong tài liệu đặc tả `Nhom11_NutriTrack_HKV.docx`.

```
nutritrack-project/
├─ backend/     # Node.js + Express + SQLite (REST API thật)
└─ android/     # Ứng dụng Android (Kotlin + Jetpack Compose) — mở bằng Android Studio
```

## 1. Chạy Backend

Yêu cầu: **Node.js >= 22.5** (khuyên dùng bản LTS mới nhất tại https://nodejs.org). Backend dùng module `node:sqlite` dựng sẵn trong Node.js thay vì gói `better-sqlite3` — nhờ vậy **không cần cài Python hay Visual Studio Build Tools** để chạy `npm install` trên Windows (gói SQLite cũ yêu cầu biên dịch native rất hay lỗi trên máy chưa có sẵn công cụ build).

```bash
cd backend
npm install
npm start
```

Server chạy tại `http://localhost:4000`. Lần chạy đầu tiên sẽ tự tạo database SQLite (`backend/data/nutritrack.sqlite`), nạp sẵn 25 món ăn mẫu và 3 tài khoản demo:

| Vai trò | Email | Mật khẩu |
|---|---|---|
| Người dùng | demo@nutritrack.vn | Demo@123 |
| Quản trị viên | admin@nutritrack.vn | Admin@123 |
| Chuyên gia dinh dưỡng | expert@nutritrack.vn | Expert@123 |

Kiểm tra nhanh: mở `http://localhost:4000/api/health` phải trả về `{"ok":true}`.

Khi chạy sẽ thấy dòng cảnh báo `ExperimentalWarning: SQLite is an experimental feature` — đây chỉ là cảnh báo bình thường của Node.js, không phải lỗi, có thể bỏ qua.

> Đã kiểm thử: toàn bộ luồng tạo schema, seed dữ liệu mẫu (25 món ăn + 3 tài khoản + lịch sử cân nặng/nước/bữa ăn), và các truy vấn JOIN/UPSERT/transaction dùng trong API đã được chạy thử thành công với `node:sqlite`. Các gói còn lại (express, bcryptjs, jsonwebtoken, cors, morgan, exceljs, pdfkit) đều là JavaScript thuần, không cần biên dịch, nên `npm install` sẽ chạy nhanh và ổn định.

## 2. Chạy ứng dụng Android

1. Mở Android Studio → **Open** → chọn thư mục `android/`.
2. Đợi Gradle sync (lần đầu cần internet để tải Gradle + thư viện).
3. Chạy `backend` (bước 1) **trước** khi chạy app.
4. Chọn **Android Emulator** rồi bấm Run ▶. Ứng dụng đã cấu hình sẵn gọi API tới `http://10.0.2.2:4000/` — đây là địa chỉ localhost máy tính khi nhìn từ emulator, không cần đổi gì thêm.
5. Nếu chạy trên **điện thoại thật**: đảm bảo điện thoại và máy tính cùng mạng Wi-Fi, đổi `API_BASE_URL` trong `android/app/build.gradle.kts` thành `http://<IP-LAN-máy-tính>:4000/`, và thêm IP đó vào `android/app/src/main/res/xml/network_security_config.xml`.
6. Đăng nhập bằng 1 trong 3 tài khoản demo ở trên để xem đầy đủ chức năng (tài khoản admin/expert sẽ thấy thêm mục quản trị/tư vấn trong màn Hồ sơ).

## 3. Bảng đối chiếu chức năng (FR01–FR25) ↔ nơi hiện thực

| Mã | Chức năng | Backend (API) | Android (màn hình) |
|---|---|---|---|
| FR01 | Đăng ký tài khoản | `POST /api/auth/register` | Màn Đăng ký |
| FR02 | Đăng nhập | `POST /api/auth/login` | Màn Đăng nhập |
| FR03 | Quên mật khẩu | `POST /api/auth/forgot-password`, `reset-password` | Màn Quên mật khẩu (2 bước, OTP demo hiện trên màn hình) |
| FR04 | Cập nhật hồ sơ cá nhân | `PUT /api/users/me` | Hồ sơ → Chỉnh sửa hồ sơ |
| FR05 | Thiết lập mục tiêu sức khỏe | `PUT /api/users/me/goal` | Hồ sơ → Mục tiêu sức khỏe |
| FR06 | Tính chỉ số BMI | `GET /api/users/me/bmi` | Hồ sơ → Chỉ số BMI |
| FR07 | Gợi ý calo hằng ngày | `GET /api/users/me/calorie-suggestion` (tự tính khi thiết lập mục tiêu) | Hiển thị trong màn Mục tiêu sức khỏe |
| FR08 | Ghi nhận bữa ăn | `POST/GET /api/diary` | Tab Nhật ký |
| FR09 | Tìm kiếm thực phẩm | `GET /api/foods?q=` | Màn Tìm kiếm thực phẩm |
| FR10 | Thêm thực phẩm vào nhật ký | `POST /api/diary` | Màn Tìm kiếm thực phẩm (chọn món / nhập thủ công) |
| FR11 | Tính tổng calo đã nạp | `GET /api/diary/summary` | Trang chủ + Nhật ký |
| FR12 | Theo dõi chất dinh dưỡng | `GET /api/diary/summary` | Trang chủ (Protein/Carbs/Fat) + Báo cáo |
| FR13 | Cảnh báo vượt mức calo | `over_limit` trong `/api/diary/summary` | Banner cảnh báo ở Trang chủ |
| FR14 | Ghi nhận nước uống | `POST/GET /api/water` | Trang chủ (widget nước) |
| FR15 | Nhắc nhở uống nước | `PUT/GET /api/water/reminder` | Hồ sơ → Thông báo (bật/tắt, WorkManager) |
| FR16 | Ghi nhận cân nặng | `POST /api/weight` | Hồ sơ → Cân nặng & tiến độ |
| FR17 | Theo dõi tiến độ mục tiêu | `GET /api/weight/history` | Hồ sơ → Cân nặng (biểu đồ) + tab Phân tích |
| FR18 | Gợi ý thực đơn | `GET /api/reports/menu-suggestion` | Phân tích → Gợi ý thực đơn |
| FR19 | Quản lý món ăn yêu thích | `GET/POST/DELETE /api/foods/me/favorites` | Nhật ký → Yêu thích |
| FR20 | Xem báo cáo dinh dưỡng | `GET /api/reports` | Phân tích → Báo cáo chi tiết |
| FR21 | Xuất báo cáo (PDF/Excel) | `GET /api/reports/export` | Màn Báo cáo → nút Xuất PDF/Excel |
| FR22 | Tư vấn từ chuyên gia | `POST/GET /api/consult`, `/consult/all`, `/consult/thread/:id/reply` | Hồ sơ → Tư vấn (người dùng) / Hộp thư tư vấn (chuyên gia) |
| FR23 | Quản lý CSDL thực phẩm | `POST/PUT/DELETE /api/foods` (admin) | Trang quản trị → tab Thực phẩm |
| FR24 | Quản lý người dùng | `GET /api/admin/users`, lock/unlock | Trang quản trị → tab Người dùng |
| FR25 | Quản lý thông báo hệ thống | `POST/GET/DELETE /api/admin/notifications` | Trang quản trị → tab Thông báo (gửi) / Hồ sơ → Thông báo (nhận) |

Các NFR liên quan cũng được đưa vào: mật khẩu mã hoá bcrypt + JWT (NFR02), audit log mọi thao tác ghi dữ liệu quan trọng (NFR13, bảng `audit_logs`, xem tại `GET /api/admin/audit-logs`), REST API tách bạch frontend/backend (NFR14).

## 4. Giới hạn của bản demo (nên nói rõ khi bảo vệ đồ án)

- Đăng ký/đăng nhập Google (FR01) chỉ mô phỏng bằng trường `googleToken`, chưa tích hợp OAuth thật của Google.
- Quên mật khẩu (FR03): OTP được trả thẳng về response để demo offline, không gửi email/SMS thật.
- Gợi ý thực đơn (FR18) dùng thuật toán chọn ngẫu nhiên món ăn vừa ngân sách calo còn lại — không phải mô hình dinh dưỡng học chuyên sâu.
- Đa ngôn ngữ (NFR12) chưa hiện thực (toàn bộ giao diện hiện tại là tiếng Việt).
- Backend đã được chạy thử thành công (seed dữ liệu, truy vấn API) trong môi trường phát triển. Phần Android chưa build thử được trong môi trường tạo project (không có Android SDK) — cần mở bằng Android Studio trên máy bạn để build lần đầu.
