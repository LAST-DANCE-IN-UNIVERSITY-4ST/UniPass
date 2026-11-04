Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-49
Nguồn tham chiếu: `.vibe/UNI-49/SPECS.md` §6, `.vibe/UNI-49/PLAN.md`, `.vibe/UNI-49/TEST.md`

# Chương 3 — Cài đặt và thử nghiệm trang chính sách và quy định

## 3.1. Kiến trúc cài đặt

### 3.1.1. Phía client
- `app/(auth)/policy/page.tsx`: khai báo tiêu đề, mô tả trang và hiển thị `PolicyPage`; không bọc `SessionGate`.
- `features/policy/policyContent.ts`: 4 thẻ, 12 khối; mỗi khối giữ khóa tiêu đề, khóa các câu, khóa nguồn. Khối "Vé lượt" bật bảng ví dụ giá.
- `features/policy/components/PolicyPage.tsx`: đầu trang nền xanh đậm (biểu trưng, UniPass, đổi ngôn ngữ), link quay lại đăng nhập, tiêu đề, dòng cập nhật, `Tabs` điều khiển theo hash, `Footer`.
- `features/policy/components/PolicyLink.tsx`: link "Chính sách và quy định", gắn vào `LoginForm` và bước 1 của `RegisterForm`.
- `components/common/Footer.tsx`: footer dùng lại được, cùng màu với đầu trang; 4 cột (biểu trưng, liên hệ, liên kết, văn bản áp dụng), dòng bản quyền, nút "Lên đầu trang". 1 cột trên điện thoại, 2 cột từ 640px, 4 cột từ 1024px.

### 3.1.2. Phía server và CSDL
Không đổi. Không có endpoint, không có migration.

## 3.2. Cài đặt chi tiết

- Số tiền trên trang là chữ trong từ điển, chép từ văn bản (8.595 đ, 18.625 đ, 3.450 đ, 4.000 đ; 50.000 / 200.000 / 500.000 / 250.000 đ). Trang không tính cước.
- Bản tiếng Anh giữ nguyên số hiệu văn bản (3316/QĐ-UBND, 07/2019/NQ-HĐND…).
- Link ngoài (Sở Giao thông Vận tải Hà Nội, vedientuonline.com.vn) mở tab mới với `rel="noopener noreferrer"`.

## 3.3. Kết quả thử nghiệm

### 3.3.1. Môi trường
- Windows 11, Node.js 24, Vitest 4.1.12, `@testing-library/react`, jsdom.
- Lệnh: `npm test` trong `frontend/`.

### 3.3.2. Ca kiểm thử theo đặc tả

| Ca | Mô tả | Kết quả |
|---|---|---|
| T1 | 4 thẻ đúng thứ tự, thẻ đầu đang mở | Đạt |
| T2 | Thẻ Liên thông: tuyến 2A, 3.1, từ 01/09/2026, một thẻ đang hoạt động, QR 30 giây | Đạt |
| T3 | Thẻ Giá vé: hai công thức; bảng ví dụ 8.595 đ, 18.625 đ, 3.450 đ, 4.000 đ | Đạt |
| T4 | Giữ cước đến cuối tuyến, hoàn phần chênh lệch, quên quẹt xuống không hoàn | Đạt |
| T5 | Giá vé ngày, tuần, tháng; hạn tính từ lần dùng đầu | Đạt |
| T6 | Từ đủ 60 tuổi; Vành đai 1 01/07/2026–30/06/2027, trừ xe buýt du lịch | Đạt |
| T7 | Năm văn bản; mật khẩu tối thiểu 8 ký tự; sai 5 lần khóa 15 phút | Đạt |
| T8 | Dòng "Cập nhật 29/10/2026"; mỗi khối có dòng "Nguồn:" | Đạt |
| T9 | Tiếng Anh: tên thẻ dịch, số hiệu văn bản giữ nguyên | Đạt |
| T10, T11 | Link chính sách tới `/policy` ở `PolicyLink`, form đăng nhập, form đăng ký | Đạt |
| T12 | Test cũ của form đăng nhập, đăng ký vẫn đạt | Đạt |
| T13 | Trang không gọi API | Đạt |
| T14 | Footer: liên hệ, `tel:0123456789`, `mailto:fmc@unipass.vn` | Đạt |
| T15 | Footer: link trang, link ngoài mở tab mới, 5 văn bản trỏ `/policy#rules`, không có mạng xã hội | Đạt |
| T16 | Mở `/policy#rules` thì thẻ Quy định đang mở | Đạt |
| T17 | Dòng bản quyền; nút lên đầu trang người dùng đã xem khi duyệt giao diện | Đạt |

### 3.3.3. Kiểm thử đơn vị

| Ca | Kiểm chứng | Kết quả |
|---|---|---|
| U1 | Thứ tự thẻ `system`, `fares`, `concessions`, `rules` | Đạt |
| U2 | Mỗi khối có ít nhất một câu và một khóa nguồn | Đạt |
| U3 | Mỗi khóa nội dung có trong cả `vi.json` và `en.json` | Đạt |

### 3.3.4. Kiểm tra tĩnh và build
- `npm test`: 26 file, 208/208 ca đạt (ca mới: 23 ca giao diện, 75 ca đơn vị).
- `npx tsc --noEmit`: không lỗi. `npm run lint`: không lỗi.
- `check-i18n.mjs`: 276 khóa × 2 ngôn ngữ OK. `check-design-tokens.mjs`: 59 file OK.
- `npm run build`: thành công, `/policy` là trang tĩnh.

## 3.4. Đối chiếu spec

| Spec | Mã | Ca test | Kết quả |
|---|---|---|---|
| §1.1 A1–A7 | `policyContent.ts` thẻ `system` | T2, U1–U3 | Đạt |
| §1.1 B1–B8, Q7, Q8 | thẻ `fares`, `FareExamplesTable` | T3–T5 | Đạt |
| §1.1 C1–C4 | thẻ `concessions` | T6 | Đạt |
| §1.1 D1–D4, E1–E3 | thẻ `rules` | T7 | Đạt |
| Q4, Q10 | `PolicyPage.tsx` | T1, T8 | Đạt |
| Q9 | `en.json` | T9, U3 | Đạt |
| Q11 | `PolicyLink.tsx`, `LoginForm.tsx`, `RegisterForm.tsx` | T10–T12 | Đạt |
| Q2 A, Q5 A | `policy/page.tsx` | T13 | Đạt |
| Q13–Q19 | `Footer.tsx`, `PolicyPage.tsx` | T14–T17 | Đạt |

## 3.5. Giao diện kết quả

- Trang `/policy`: đầu trang nền xanh đậm, tiêu đề "Chính sách và quy định", 4 thẻ; mỗi khối là một thẻ trắng viền mảnh, cuối khối có dòng nguồn. Thẻ Giá vé có bảng ví dụ giá.
- Footer cùng màu đầu trang, 4 cột trên máy tính, xếp dọc trên điện thoại; nút tròn lên đầu trang màu xanh.
- Màn đăng nhập và đăng ký có thêm link "Chính sách và quy định".

Kết đoạn: 17 ca theo đặc tả và 3 nhóm kiểm thử đơn vị đều đạt; lint, kiểm tra i18n, kiểm tra token màu và build đều qua.
