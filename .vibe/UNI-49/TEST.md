# Tests: UNI-49

Status: `APPROVED` (auto-advance, covered by approve 1). Kết quả bước 4: 29/10/2026

Cases below are generated from the spec. Leave Result empty until step 4.

## Generated cases

| Id | Spec section | Kind (function / screen) | Input | Expected | Result |
|---|---|---|---|---|---|
| T1 | Q4 | screen | Mở `/policy`, tiếng Việt | 4 thẻ theo thứ tự: "Liên thông", "Giá vé", "Miễn giảm", "Quy định"; thẻ đầu đang mở | Đạt |
| T2 | A2, A3, A5 | screen | Thẻ "Liên thông" | Có câu về 2A (Cát Linh – Hà Đông), 3.1 (Nhổn – Cầu Giấy), từ 01/09/2026; một tài khoản chỉ một thẻ đang hoạt động; QR đổi mỗi 30 giây | Đạt |
| T3 | B1, B3, Q8 | screen | Thẻ "Giá vé" | Công thức xe buýt 3.000 + 450 đ/km, metro 8.000 + 850 đ/km; bảng ví dụ có 8.595 đ, 18.625 đ, 3.450 đ, 4.000 đ | Đạt |
| T4 | B4 | screen | Thẻ "Giá vé" | Câu giữ cước đến cuối tuyến khi lên xe, hoàn phần thừa khi xuống, quên quẹt xuống thì không hoàn | Đạt |
| T5 | B5, B6 | screen | Thẻ "Giá vé" | Vé ngày 50.000 đ, vé tuần 200.000 đ, vé tháng 500.000 đ / 250.000 đ; hạn tính từ lần dùng đầu | Đạt |
| T6 | C1, C3 | screen | Thẻ "Miễn giảm" | "từ đủ 60 tuổi"; Vành đai 1 miễn cước 01/07/2026–30/06/2027, trừ xe buýt du lịch | Đạt |
| T7 | D1–D3, E1, E2 | screen | Thẻ "Quy định" | Có "3316/QĐ-UBND", "3553/QĐ-UBND", "07/2019/NQ-HĐND", "5290/QĐ-UBND", "3680/QĐ-UBND"; mật khẩu tối thiểu 8 ký tự; sai 5 lần khóa 15 phút | Đạt |
| T8 | Q10 | screen | Mở `/policy` | Dòng "Cập nhật 29/10/2026"; mỗi nhóm của thẻ đang mở có một dòng bắt đầu bằng "Nguồn:" | Đạt |
| T9 | Q9 | screen | Mở `/policy` với ngôn ngữ `en` | Thẻ "How it works", "Fares", "Concessions", "Rules"; số hiệu "3316/QĐ-UBND" giữ nguyên | Đạt |
| T10 | Q11 | screen | `PolicyLink` | Link tên "Chính sách và quy định", `href="/policy"` | Đạt |
| T11 | Q11 | screen | `LoginForm`; `RegisterForm` bước 1 | Mỗi form có link "Chính sách và quy định" tới `/policy` | Đạt |
| T12 | §1.2.1 | screen | Bộ test `LoginForm`, `RegisterForm` hiện có | Vẫn đạt, không sửa | Đạt (bộ LoginForm, RegisterForm hiện có, trong `npm test` 208/208) |
| T13 | Q5 A, D3 | screen | Mở `/policy` với API giả ghi lại cuộc gọi | Không có cuộc gọi API nào | Đạt |
| T14 | Q13 | screen | `Footer` | Cột "Thông tin liên hệ": "Sở Xây dựng Hà Nội"; link `tel:0123456789`; link `mailto:fmc@unipass.vn` | Đạt |
| T15 | Q14, Q15 B, Q16 | screen | `Footer` | Link "Chính sách và quy định" → `/policy`; "Sở Xây dựng Hà Nội" → `https://soxaydung.hanoi.gov.vn`, mở tab mới; 5 dòng văn bản (3316, 3553, 07/2019, 5290, 3680) đều trỏ `/policy#rules`; không có link mạng xã hội | Đạt |
| T16 | Q15 B | screen | Mở `/policy` với hash `#rules` | Thẻ "Quy định" đang mở (thấy "Văn bản áp dụng") | Đạt |
| T17 | Q17 | screen | `Footer` | Có dòng bản quyền "© 2026 - Sở Xây dựng Hà Nội"; nút "Lên đầu trang" chỉ hiện khi đã cuộn (không kiểm trong jsdom, xem ở bước 3a) | Đạt (dòng bản quyền, Vitest); nút "Lên đầu trang" do người dùng xem ở bước 3a (`approve ui`) |

## Unit behaviors

Designed at step 2 from the spec (`docs/agent/unit-test.md` §3). Encoded and run at step 4.

| Id | Spec section | Given | When | Then (observable) | Oracle | Catches |
|---|---|---|---|---|---|---|
| U1 | Q4 | `POLICY_TABS` | đọc thứ tự khóa thẻ | `system`, `fares`, `concessions`, `rules` | Q4 B | thiếu hoặc đảo thẻ |
| U2 | Q10 | `POLICY_TABS` | mọi nhóm | có ít nhất một mục và một khóa nguồn | Q10 | nhóm không ghi nguồn |
| U3 | Q9, rule i18n | `POLICY_TABS` và hai từ điển | tra mọi khóa (tiêu đề, mục, nguồn) bằng `translate("vi", …)` và `translate("en", …)` không fallback | không khóa nào trả về chính nó | Q9 | khóa thiếu trong một từ điển |

## Unit-test run

Filled at step 4 after the generated cases pass.

| File | Command | Result | Note |
|---|---|---|---|
| `tests/components/policy/PolicyPage.test.tsx`, `PolicyLink.test.tsx`, `tests/components/common/Footer.test.tsx` | `npx vitest run tests/components/policy tests/components/common` | 23/23 đạt | Lần chạy đầu: 15 ca lỗi vì test render không bọc `I18nProvider` (khóa nội dung dựng động không có fallback, chỉ hiện tên khóa) và vì dự án không cài `jest-dom`. Sửa test: bọc provider như `Providers` của app, dùng `getAttribute`/`toBeTruthy`/`toBeNull`. Không đổi giá trị kỳ vọng, không đổi mã sản phẩm |
| `tests/unit/policy/policyContent.test.ts` | `npx vitest run tests/unit/policy` | 75/75 đạt (U1; U2 mỗi nhóm; U3 mỗi khóa nội dung, cả vi và en) | |
| Cả bộ frontend | `npm test` | 26 file, 208/208 đạt | T12: test `LoginForm`, `RegisterForm` cũ vẫn đạt |
| Kiểm tra khác | `npx tsc --noEmit`; `npm run lint`; `check-i18n.mjs`; `check-design-tokens.mjs`; `npm run build` | exit 0; exit 0; OK (276 khóa × 2); OK (59 file); build OK, route `/policy` tĩnh | |
