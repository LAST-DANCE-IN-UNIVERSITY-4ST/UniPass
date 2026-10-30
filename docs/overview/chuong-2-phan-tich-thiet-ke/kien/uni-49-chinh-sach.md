Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-49
Nguồn tham chiếu: `.vibe/UNI-49/SPECS.md`, `.vibe/UNI-49/PLAN.md`

# Chương 2 — Phân tích và thiết kế trang chính sách và quy định

## 2.1. Yêu cầu chức năng

### 2.1.1. Hành khách và khách chưa đăng nhập
- Mở `/policy` từ link "Chính sách và quy định" dưới form đăng nhập hoặc ở bước 1 của form đăng ký (SPECS Q11).
- Đọc 4 thẻ: Liên thông, Giá vé, Miễn giảm, Quy định (Q4). Mỗi khối có dòng nguồn văn bản và trang có dòng "Cập nhật 29/10/2026" (Q10).
- Đổi ngôn ngữ vi/en (Q9).
- Ở footer: gọi số điện thoại, gửi email liên hệ, mở các link, bấm một văn bản để sang thẻ Quy định, bấm nút lên đầu trang (Q13–Q17).

### 2.1.2. Nhân viên
- Cùng nội dung với hành khách; trang không phân biệt người xem và không cần đăng nhập (Q3).

## 2.2. Xác định yêu cầu

### 2.2.1. Quy tắc nghiệp vụ trên giao diện

| Quy tắc | Trên giao diện | Nguồn |
|---|---|---|
| Không tự đồng ý điều khoản | Trang chỉ để đọc, không có ô đồng ý, không ghi `tblPassengerConsent` (bảng này ngoài P0) | Q2 A |
| Không tính cước ở trình duyệt | Mọi số tiền là chữ trích văn bản trong từ điển; trang không gọi API | Q5 A, `CLAUDE.md` |
| Số liệu khóa | 8.595 đ (2A ga 1 → 2), 18.625 đ (ga 1 → 12), 3.450 đ (buýt 1 km điện tử), 4.000 đ (buýt 1 km tiền mặt) | `can-cu-qd-3316.md` §2.3, §4.1 |
| Giữ và hoàn cước xe buýt | Lên xe giữ cước đến cuối tuyến; xuống xe hoàn phần chênh lệch; quên quẹt xuống không hoàn | `00-danh-gia-va-pham-vi.md` §1 |
| Miễn vé người cao tuổi | "từ đủ 60 tuổi" | `can-cu-qd-3316.md` §2.5 |
| Phiên đăng nhập | Nhân viên một phiên; hành khách giữ tối đa 30 ngày | srs-01 UP-IAM-23, UP-IAM-24 |
| Liên hệ | Điện thoại 0123456789, email fmc@unipass.vn; không ghi địa chỉ, không mạng xã hội | Q13, Q16, Q19 |

### 2.2.2. Yêu cầu hệ thống
- Trang công khai, không `SessionGate`; prerender tĩnh khi build.
- Chữ đủ ở `vi.json` và `en.json`; màu chỉ lấy từ token; dùng được ở 360–440px và ≥1024px.

## 2.3. Phân tích

### 2.3.1. Phân tích tĩnh

```mermaid
flowchart LR
  K((Khách / hành khách)) --> LG[/login/]
  K --> RG[/register/]
  LG -- link Chính sách và quy định --> PO[/policy: 4 thẻ/]
  RG -- link ở bước 1 --> PO
  PO --> FT[Footer: liên hệ, liên kết, văn bản]
  FT -- /policy#rules --> PO
```

Khái niệm phía client: Thẻ (`PolicyTab`: khóa, nhãn, danh sách khối), Khối (`PolicyGroup`: tiêu đề, các câu, nguồn, có hay không bảng ví dụ giá).

### 2.3.2. Phân tích động

Mở thẻ theo hash: khi tải trang và mỗi lần sự kiện `hashchange` xảy ra, `PolicyPage` đọc `window.location.hash`. Nếu hash là tên một thẻ (`system`, `fares`, `concessions`, `rules`) thì mở thẻ đó và cuộn tới vùng thẻ. Footer dùng thẻ `<a>` thường cho các văn bản, để trên chính `/policy` trình duyệt phát `hashchange`.

## 2.4. Thiết kế

### 2.4.1. Lớp thiết kế

| Tầng | Thành phần |
|---|---|
| Trang (App Router) | `app/(auth)/policy/page.tsx` |
| Dữ liệu nội dung | `features/policy/policyContent.ts`: `POLICY_TABS`, `FARE_EXAMPLE_KEYS`, `isPolicyTabKey` (chỉ giữ khóa i18n) |
| Thành phần màn hình | `PolicyPage` (đầu trang, `Tabs`, `PolicyGroupSection`, `FareExamplesTable`), `PolicyLink` |
| Thành phần dùng chung | `components/common/Footer.tsx`: 4 cột, bản quyền, nút lên đầu trang |
| Sửa | `LoginForm`, `RegisterForm` (thêm `PolicyLink`); `vi.json`, `en.json` (namespace `policy`, `footer`) |

### 2.4.2. Lược đồ cơ sở dữ liệu

Không đổi. Trang không đọc, không ghi bảng nào.

Kết đoạn: nội dung tách khỏi giao diện. Danh sách khóa nằm ở `policyContent.ts`, chữ nằm ở hai từ điển, nên muốn sửa một quy định chỉ cần sửa chữ, không cần sửa thành phần.
