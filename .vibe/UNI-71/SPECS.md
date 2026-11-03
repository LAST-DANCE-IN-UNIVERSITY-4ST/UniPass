# Spec: UNI-71 — Frontend (màn Đo / mạng–cổng)

Status: `APPROVED` (`approve 1` 2026-11-02)
Database: `docs/database/02-organization-network.md` (đọc danh mục); P0 theo `00-danh-gia-va-pham-vi.md`
SRS / demo: `docs/specs/bao/00-module-do.md` §6; `docs/specs/architecture/02-cong-nghe-va-demo.md` §4; `docs/specs/kien/srs-01-dang-nhap.md` UP-IAM-07
Backend sẵn: UNI-59 GET `/routes`, `/stops`, `/afc-devices` (public); seed `SEED_NETWORK_DEMO`
FE hiện tại: `frontend/src/app/(dashboard)/gate/page.tsx` = `PagePlaceholder` (UNI-44 nav)
Overview: chưa có trang UNI-71; đã đọc overview UNI-59

## 1. Behavior (chỉ câu đã có nguồn — phần còn lại = Answer)

1.1 **Vị trí màn cổng trong nav** đã có: `/gate`, nhãn «Cổng soát vé» (`navConfig.ts`; module Đo §6).

1.2 **Luồng demo cổng** (demo §4 bước 4–7): trên máy tính chọn tuyến / điểm / chiều lên|xuống; quét QR (hoặc ô dán chuỗi khi camera lỗi); API ghi lần quẹt; hiện Cho đi / từ chối. Không tính cước trên Next.js (demo §2; frontend rule).

1.3 **Xác thực thiết bị** (UP-IAM-07 / Q33): trang cổng demo là thiết bị đã đăng ký; token thiết bị, **không** đăng nhập tài khoản người dùng. Bảng lưu băm token (`tblDeviceCredential` / Q35) **chưa** chốt P0 — Answer phải nói cách demo trong UNI-71.

1.4 **Danh mục mạng** (UNI-59 Q3 b): backend đã có GET list tuyến/điểm/thiết bị để cổng chọn; **không** CRUD admin mạng (UNI-59 Q1 a).

1.5 **Tap/ride HTTP**: trong `server/.../controller` hiện **chưa** thấy endpoint quẹt. Màn «quét rồi ghi lần quẹt» phụ thuộc Answer Q2 (chỉ UI chọn danh mục; hoặc FE + BE tap trong task này; hoặc stub).

1.6 **Phạm vi màn cụ thể của UNI-71**: Answer Q1 — không đoán (cổng đầy đủ / chỉ form chọn mạng / thêm màn khác).

## 2. Out of scope (trừ khi Answer bắt buộc)

- CRUD quản trị tuyến/điểm (UNI-59 Q1 a).
- Công thức giá / hold / release trên browser.
- App native; mTLS thiết bị (srs-01: chỉ giấy).
- Camera QR thật nếu Answer chọn chỉ ô dán chuỗi trong task này.

## 3. Data (đọc qua API — không migration mới trừ Answer)

| Nguồn | Đọc | Ghi chú |
|---|---|---|
| GET `/routes`, `/stops`, `/afc-devices` | List seed | UNI-59 |
| API quẹt (nếu có trong phạm vi) | Gửi QR + ngữ cảnh cổng | Chưa có controller — Q2 |
| Token thiết bị | Header/body theo Answer | UP-IAM-07; Q35 mở |

## 4. Questions

| Id  | Docs checked                                       | Question                                                                                                                                                                                                                                                                                                                                                                | Answer           |
| --- | -------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ---------------- |
| Q1  | module Đo §6; demo §4; `/gate` placeholder; UNI-59 | **CRITICAL — Phạm vi màn UNI-71.** Chọn một: **(a)** Chỉ thay `PagePlaceholder` `/gate` bằng form chọn tuyến + điểm + chiều + thiết bị (gọi GET UNI-59); **chưa** quẹt. **(b)** Màn cổng đủ demo §4: chọn ngữ cảnh + ô dán chuỗi QR (+ camera nếu chốt); gọi API quẹt khi có. **(c)** (b) + camera quét QR. **(d)** Khác — mô tả rõ (vd. thêm màn danh mục mạng riêng). | a                |
| Q2  | controller (chưa tap); demo §4; UP-IAM-07          | **CRITICAL — API quẹt.** Nếu Q1 = b/c: **(a)** UNI-71 **chỉ FE**; mock/stub phản hồi Cho đi/từ chối (không ghi DB). **(b)** UNI-71 gồm **BE tap tối thiểu** + FE (task lớn hơn — nêu bảng/P0). **(c)** Chặn: làm Q1 a trước; tap để task sau khi có API ride. Đề xuất **(c)** nếu chưa có BE quẹt.                                                                      | Q1 chọn A rồi, c |
| Q3  | UP-IAM-07; Q33; Q35 mở                             | **Auth trang** `/gate`**.** **(a)** Giữ trong App Shell đã login staff (như nav hiện tại) — lệch chữ UP-IAM-07 nhưng khớp shell UNI-44. **(b)** Route public `/gate` + nhập/cố định device token demo (seed `BUS-VAL-DEMO-01`). **(c)** Khác.                                                                                                                           | a                |
| Q4  | demo §4 «ô dán chuỗi»                              | Camera trong UNI-71: **(a)** Không — chỉ ô dán chuỗi. **(b)** Có camera + fallback ô dán. Chỉ hỏi nếu Q1 = b/c.                                                                                                                                                                                                                                                         | ko áp dụng       |
| Q5  | UNI-59 seed Q4; Responsive                         | Viewport: **(a)** Desktop cổng `>=1024px` là chính (demo §1). **(b)** Phải dùng được cả mobile.                                                                                                                                                                                                                                                                         | b                |
| Q6  | Playwright skill; automation-test                  | E2E Playwright cho màn này trong UNI-71: **(a)** Có (sau approve 3). **(b)** Chỉ Vitest component; Playwright task sau.                                                                                                                                                                                                                                                 | Có, a            |

## 5. References

| Name | Kind | URL / path | Asked | Decision |
|---|---|---|---|---|
| (không thêm thư viện trừ Answer yêu cầu `@zxing`/camera) | | | | |

## 6. Đối chiếu spec

Trạng thái: `KHỚP SPEC` (2026-11-02 bước 4: T1–T7 Đạt; U1–U3 Đạt)

| Spec | Mã | Ca test | Kết quả |
|---|---|---|---|
| Q1 a form 4 Select | `GateContextForm` | T1–T3, T6 | Đạt |
| Q2 c không quẹt | không nút Quẹt/Cho đi; chỉ GET | T4, U3 | Đạt |
| Q1 a lỗi tải | Alert loadError | T5 | Đạt |
| Q6 a e2e | `e2e/gate-context.spec.ts` | T7 | Đạt |
| U1–U2 labels | `direction.ts` | U1–U2 | Đạt |

### Review (bước 4)

- CRITICAL tiền / phê duyệt / schema: không — form chỉ đọc catalog + state chiều.
- Findings: không Blocker/Major. Playwright cần `localhost` (không `127.0.0.1`) vì Next 16 `allowedDevOrigins`.
- Verdict: `KHỚP SPEC`.
