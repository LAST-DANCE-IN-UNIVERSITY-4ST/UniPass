Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-44
Nguồn tham chiếu: `.vibe/UNI-44/SPECS.md` §6, `.vibe/UNI-44/PLAN.md`, `.vibe/UNI-44/TEST.md`

# Chương 3 — Cài đặt và thử nghiệm khung giao diện App Shell và phân hệ điều hướng

## 3.1. Kiến trúc cài đặt

### 3.1.1. Cấu trúc thư mục Client
Toàn bộ mã nguồn giao diện và bố cục được đặt trong thư mục `frontend/src/`:
- `components/layout/`:
  - `AppShell.tsx`: Vỏ bọc tổng hợp `Layout hasSider`, `Layout.Sider` (collapsible, collapsedWidth 80px), `Layout.Content` và Drawer/BottomNav di động.
  - `AppHeader.tsx`: Thanh tiêu đề thương hiệu xanh FMC UniPass, nút thu gọn, bộ chuyển đổi ngôn ngữ pill, nút chuông thông báo, menu tài khoản.
  - `SidebarNavigation.tsx`: Danh mục điều hướng phân biệt theo `UserType`, đánh dấu mục active và tooltip khi thu gọn.
  - `BottomNav.tsx`: Thanh điều hướng chân trang 5 nút cho hành khách trên màn hình điện thoại.
  - `ProtectedRoute.tsx`: Bảo vệ phiên đăng nhập, cờ đổi mật khẩu và phân quyền route.
  - `PagePlaceholder.tsx`: Giao diện card giữ chỗ chuẩn hóa toàn bộ trang chưa có nội dung.
  - `navConfig.ts`: Cấu hình danh mục menu, icon Ant Design và hàm logic `isAllowedRoute`.
- `app/(dashboard)/`:
  - `layout.tsx`: Bọc toàn bộ các trang trong `ProtectedRoute` và `AppShell`.
  - 13 thư mục trang: `dashboard`, `settlement`, `statements`, `approvals`, `staff`, `gate`, `fraud-alerts`, `tickets`, `card`, `wallet`, `history`, `profile`, `change-password`.

### 3.1.2. Phía Server API và CSDL
Không đổi. Sử dụng phiên đăng nhập và các API từ UNI-13.

## 3.2. Cài đặt chi tiết phía Client

### 3.2.1. Cấu hình điều hướng và phân quyền (`navConfig.ts`)
- Định nghĩa mảng `STAFF_NAV_ITEMS` (7 phần tử) và `PASSENGER_NAV_ITEMS` (5 phần tử).
- Hàm `isAllowedRoute(pathname, userType)` đảm bảo quyền hạn:
  - Cho phép truy cập chung vào `/profile` và `/change-password` cho cả hai loại tài khoản.
  - Chặn nhân viên vào các trang hành khách độc quyền (`/tickets`, `/card`, `/wallet`, `/history`).
  - Chặn hành khách vào các trang nghiệp vụ quản trị.

### 3.2.2. Trang Hồ sơ cá nhân (`profile/page.tsx`)
- Tận dụng toàn bộ chiều rộng nội dung (full layout width).
- Thẻ thông tin định danh sử dụng `Descriptions` với `column={1}`, hiển thị mỗi trường trên một dòng độc lập, nhãn đồng đều 240px: Họ và tên, Email đăng ký, Mã định danh tài khoản (`userAccountId`), Loại tài khoản, Đơn vị/Tổ chức, Nhóm vai trò (`roles`), Quyền hạn hệ thống (`permissions`).
- Tích hợp liên kết phím tắt tiện ích và thông tin bảo mật, đường dây nóng hỗ trợ kỹ thuật `1900 6886`.

### 3.2.3. Trang Đổi mật khẩu (`change-password/page.tsx`)
- Tích hợp trực tiếp vào phân hệ dashboard, loại bỏ trang thừa tại `(auth)/change-password` để tránh xung đột định tuyến song song của Next.js Turbopack.
- Nhúng component `ChangePasswordForm` với thuộc tính `inAppShell` ẩn các nút thừa (LanguageSwitcher, nút đăng xuất kép), hiển thị hài hòa trong thẻ cài đặt kèm bảng quy tắc mật khẩu an toàn.

## 3.3. Kết quả thử nghiệm và kiểm định

### 3.3.1. Môi trường kiểm thử
- Hệ điều hành: Windows 11, Node.js v24.14.0.
- Công cụ kiểm thử: Vitest 4.1.12, `@testing-library/react`, jsdom.
- Lệnh chạy: `npm test` trong thư mục `frontend/`.
- Kết quả kiểm thử toàn diện: **22/22 test files, 110/110 tests PASS (100%)**.

### 3.3.2. Bảng kết quả các ca kiểm thử theo đặc tả (TEST.md)

| Ca kiểm thử | Phân loại | Mô tả kịch bản | Kết quả |
|---|---|---|---|
| T1 | Screen | Render `AppHeader` hiển thị chi tiết tài khoản Staff, nút ngôn ngữ, thông báo, logo | PASS |
| T2 | Screen | Bấm đăng xuất từ menu tài khoản, xóa phiên máy chủ và chuyển hướng `/login` | PASS |
| T3 | Screen | Render `SidebarNavigation` hiển thị đủ 7 mục menu Staff | PASS |
| T4 | Screen | Render `SidebarNavigation` hiển thị đủ 5 mục menu Passenger | PASS |
| T5 | Screen | Đánh dấu trạng thái active chính xác theo pathname hiện tại | PASS |
| T6 | Function | Chặn khách chưa đăng nhập truy cập dashboard, chuyển hướng `/login` | PASS |
| T7 | Function | Chặn tài khoản có `mustChangePassword=true`, chuyển hướng `/change-password` | PASS |
| T8 | Function | Chặn tài khoản Staff truy cập trang độc quyền của Passenger, chuyển về `/dashboard` | PASS |
| T9 | Function | Chặn tài khoản Passenger truy cập trang quản trị Staff, chuyển về `/tickets` | PASS |
| T10 | Screen | Render `PagePlaceholder` hiển thị chuẩn tiêu đề, tag tiến độ, breadcrumbs | PASS |
| T11 | Screen | Mở Drawer mobile điều hướng bằng nút bấm hamburger trên điện thoại | PASS |
| T12 | Screen | Render thanh điều hướng chân trang `BottomNav` 5 nút cho Passenger di động | PASS |

### 3.3.3. Bảng kết quả kiểm thử đơn vị (Unit Behaviors)

| Ca kiểm thử | Hàm kiểm thử | Mục đích kiểm chứng | Kết quả |
|---|---|---|---|
| U1 | `getNavItemsForUserType("STAFF")` | Trả về đúng 7 đường dẫn của nhân viên | PASS |
| U2 | `getNavItemsForUserType("PASSENGER")` | Trả về đúng 5 đường dẫn của hành khách | PASS |
| U3 | `isAllowedRoute` cho PASSENGER | Từ chối truy cập toàn bộ 7 trang của nhân viên | PASS |
| U4 | `isAllowedRoute` cho STAFF | Từ chối trang độc quyền của hành khách, cho phép trang hồ sơ chung | PASS |

### 3.3.4. Kiểm tra tiêu chuẩn tĩnh và Build Production
- `check-design-tokens.mjs`: **54/54 files OK** (0 vi phạm màu hex hoặc CSS trái quy chuẩn).
- `check-i18n.mjs`: **184 keys × 2 locales OK** (Đồng bộ tuyệt đối tiếng Việt và tiếng Anh).
- `npx tsc --noEmit`: 0 lỗi type.
- `npm run lint`: 0 lỗi, 0 cảnh báo.
- `next build`: Biên dịch thành công 19/19 routes tĩnh (Static pre-rendered content).

## 3.4. Các giao diện kết quả

### 3.4.1. Phía nhân viên vận hành
- Giao diện Dashboard với thanh bên Sidebar 7 mục nghiệp vụ quản trị, thanh tiêu đề AppHeader nền xanh FMC tích hợp thông tin tài khoản, menu dropdown, nút thông báo và chuyển ngôn ngữ.
- Trang Hồ sơ cá nhân hiển thị mỗi trường định danh trên một dòng độc lập, bảng phím tắt quản trị và hỗ trợ kỹ thuật.
- Trang Đổi mật khẩu trong dashboard shell kèm bảng chính sách an toàn.

### 3.4.2. Phía hành khách
- Giao diện dành cho hành khách với thanh bên 5 mục dịch vụ công dân trên máy tính, thanh BottomNav chân trang trên điện thoại di động.
- Các trang chức năng giữ chỗ hiển thị thẻ thông tin "Đang phát triển" sạch đẹp, chuẩn nhận diện thương hiệu.

Kết đoạn: Toàn bộ 110 ca kiểm thử tự động, 12 ca kịch bản đặc tả và các công cụ kiểm tra quy chuẩn thiết kế đều đạt 100%; bộ khung giao diện App Shell UNI-44 hoàn thành xuất sắc yêu cầu, sẵn sàng dán vào đồ án tốt nghiệp.
