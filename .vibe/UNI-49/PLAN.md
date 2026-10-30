# Plan: UNI-49 — Màn chính sách khi đăng nhập

Status: `APPROVED` (auto-advance, covered by approve 1)
Spec: `.vibe/UNI-49/SPECS.md` (APPROVED 29/10/2026)

## 1. Framework

Next.js App Router + Ant Design + Tailwind + i18n (`frontend/`), đã duyệt. Không backend, không endpoint, không migration, không thư viện mới (Q2 A, Q5 A). Màn không tính cước: mọi số tiền là chữ tĩnh trích văn bản trong `vi.json`/`en.json` (Q5 A, rule `unipass-frontend`). Các mốc giá bắt buộc xuất hiện dưới dạng chữ để kiểm: 8.595 đ, 18.625 đ, 4.000 đ (SPECS B3) và quy tắc giữ/hoàn cước xe buýt (B4).

## 2. Functions

| Id | Thành phần | Vào | Ra | Spec |
|---|---|---|---|---|
| F1 | `POLICY_TABS` (hằng, `policyContent.ts`) | — | 4 thẻ theo thứ tự `system`, `fares`, `concessions`, `rules`; mỗi thẻ có danh sách nhóm, mỗi nhóm có danh sách mục (khóa i18n) và dòng nguồn (khóa i18n) | §1.1 A–E, Q4, Q6, Q10 |
| F2 | `PolicyPage` (client component) | — | Đầu trang (biểu trưng, tiêu đề, `LanguageSwitcher`, link "Quay lại đăng nhập"), dòng "Cập nhật 29/10/2026", `Tabs` 4 thẻ. Mỗi nhóm là một khối có tiêu đề, danh sách mục, dòng "Nguồn: …" | §1.1, §1.2.2, Q3, Q4, Q10 |
| F3 | `FareExamplesTable` (trong `PolicyPage.tsx`, hàm cục bộ) | — | Bảng ví dụ B3: 4 dòng (metro 2A ga 1→2, ga 1→12, buýt 1 km điện tử, buýt 1 km tiền mặt), cột "Số tiền" lấy chuỗi từ từ điển | B3, Q8 |
| F4 | `PolicyLink` (`features/policy/components/PolicyLink.tsx`) | — | `Link` tới `/policy`, chữ "Chính sách và quy định", cao tối thiểu 48px | Q11 |
| F5 | Trang `/policy` | — | `metadata` (tiêu đề, mô tả) + `<PolicyPage />`. Không `SessionGate`: ai cũng xem được, đã đăng nhập hay chưa | Q2 A, Q3 |

Ghi chú thiết kế:

- D1. Nội dung là dữ liệu: `POLICY_TABS` chỉ giữ khóa, không giữ chữ. Chữ nằm trong namespace mới `policy` của hai từ điển, cùng cấu trúc (rule `unipass-frontend-i18n`).
- D2. Bố cục một cột, rộng tối đa ~960px ở desktop, lề 16px ở điện thoại; `Tabs` của Ant Design (tự cuộn ngang khi hẹp). Màu chỉ lấy token (`unipass-design-system`).
- D3. Không gọi API, không đọc store đăng nhập.
- D4. Link chính sách đặt dưới đoạn "Hành khách chưa có tài khoản?" ở `LoginForm`, và dưới đoạn "Đã có tài khoản?" ở bước 1 của `RegisterForm` (Q11).

## 3. Files

| File | Việc | Spec |
|---|---|---|
| `frontend/src/app/(auth)/policy/page.tsx` | mới: F5 | Q2, Q11 |
| `frontend/src/features/policy/policyContent.ts` | mới: F1 | §1.1, Q6 |
| `frontend/src/features/policy/components/PolicyPage.tsx` | mới: F2, F3 | §1.1, Q4, Q8, Q10 |
| `frontend/src/features/policy/components/PolicyLink.tsx` | mới: F4 | Q11 |
| `frontend/src/features/auth/components/LoginForm.tsx` | sửa: thêm `PolicyLink` | Q11 |
| `frontend/src/features/auth/components/RegisterForm.tsx` | sửa: thêm `PolicyLink` ở bước 1 | Q11 |
| `frontend/src/lib/i18n/dictionaries/vi.json` | sửa: namespace `policy` | §1.1, Q9 |
| `frontend/src/lib/i18n/dictionaries/en.json` | sửa: namespace `policy` (agent dịch, giữ số hiệu văn bản) | Q9 |
| `frontend/src/components/common/Footer.tsx` | mới (thêm ở bước 3a, người dùng yêu cầu): F6 | Q13–Q19 |
| `vi.json`, `en.json` | sửa thêm: namespace `footer` | Q13–Q18 |

F6. `Footer` (client component, dùng lại được): nền `primary-dark`, 4 cột (1 cột ở điện thoại, 2 cột ở ≥640px, 4 cột ở ≥1024px): (1) logo `fmc-logo.svg` + "UniPass" + dòng giới thiệu; (2) Thông tin liên hệ: Sở Xây dựng Hà Nội, Trung tâm QL&ĐH GT Thành phố, điện thoại 0123456789 (`tel:`), email fmc@unipass.vn (`mailto:`), địa chỉ khi Q19 có câu trả lời; (3) Liên kết: `/policy`, `/login`, `/register`, soxaydung.hanoi.gov.vn, vedientuonline.com.vn (link ngoài mở tab mới, `rel="noopener noreferrer"`); (4) Văn bản áp dụng: QĐ 3316, QĐ 3553, NQ 07/2019, QĐ 5290, QĐ 3680, mỗi dòng trỏ `/policy#rules`; dòng bản quyền + phiên bản; nút "Lên đầu trang" (`FloatButton.BackTop`, màu primary). `PolicyPage` bỏ footer tự viết, dùng `Footer`, và mở tab theo `#hash` (`#rules` → thẻ Quy định), kể cả khi đổi hash trên cùng trang.

Không sửa: backend, `SessionGate`, `LoginBanner`, khung dashboard, token màu.

## 4. Tests (thêm ở bước 4)

| File | Loại | Ca |
|---|---|---|
| `frontend/tests/components/policy/PolicyPage.test.tsx` | Vitest + Testing Library | T1–T9 |
| `frontend/tests/components/policy/PolicyLink.test.tsx` | Vitest + Testing Library | T10, T11 |
| `frontend/tests/components/common/Footer.test.tsx` | Vitest + Testing Library | T14, T15, T17 (T16 nằm trong `PolicyPage.test.tsx`) |
| `frontend/tests/unit/policy/policyContent.test.ts` | Vitest | U1–U3 |
| `frontend/tests/components/auth/LoginForm.test.tsx`, `RegisterForm.test.tsx` | chạy lại, không sửa | T12 |

## 5. API docs

Không có endpoint thêm hay đổi. Không export `docs/api/`.

## 6. Overview docs (bước 4)

- `docs/overview/chuong-1-co-so/kien/uni-49-chinh-sach.md`
- `docs/overview/chuong-2-phan-tich-thiet-ke/kien/uni-49-chinh-sach.md`
- `docs/overview/chuong-3-cai-dat-kiem-thu/kien/uni-49-chinh-sach.md`
- Thêm dòng vào `docs/overview/00-muc-luc.md` nếu mục lục liệt kê từng chức năng.

Không đụng `docs/report/`.

## 7. Commands (trong `frontend/`)

- Bước 3a: `npx tsc --noEmit`
- Sau `approve ui`: `npm run lint`; từ gốc repo `node .cursor/skills/unipass-frontend/scripts/check-i18n.mjs`, `node .cursor/skills/unipass-design-system/scripts/check-design-tokens.mjs`
- Bước 4: `npx vitest run tests/components/policy tests/unit/policy`, rồi `npm test` (cả bộ), rồi `npm run build`
