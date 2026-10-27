# Delivery: UNI-44

## 1. Task Summary

Tác vụ **UNI-44** triển khai toàn diện bộ khung giao diện chính (App Shell) gồm Header và Sidebar phân hệ theo loại tài khoản (Staff vs Passenger) cho hệ thống Vé điện tử Liên thông UniPass theo tiêu chuẩn thiết kế `unipass-design-system` và `unipass-responsive-ui`:

- **Khung giao diện App Shell (`frontend/src/components/layout/AppShell.tsx`)**:
  - Tích hợp Ant Design `Layout.Sider` với thuộc tính `collapsible`, `collapsed`, `width={240}`, `collapsedWidth={80}`.
  - Hỗ trợ nút chuyển trạng thái thu gọn/mở rộng sidebar trực tiếp tại góc trên bên phải của Sidebar và trên Header.
  - Tự động chuyển đổi sang Navigation Drawer trên màn hình di động (< 1024px).
  - Tận dụng toàn bộ chiều rộng nội dung (full layout width).

- **Thanh tiêu đề AppHeader (`frontend/src/components/layout/AppHeader.tsx`)**:
  - Biểu trưng FMC và thương hiệu UniPass kết nối trang chủ tương ứng theo vai trò.
  - Các nút điều khiển dạng viên thuốc (pill) và hình tròn (circle) theo thiết kế trên nền xanh: nút chuyển ngôn ngữ `VI/EN`, nút chuông thông báo, nút menu tài khoản dạng dropdown.
  - Menu dropdown tài khoản hiển thị email, họ tên, mục chuyển đến **Hồ sơ cá nhân** (`/profile`), **Đổi mật khẩu** (`/change-password`), và nút **Đăng xuất** (kết thúc phiên tại máy chủ và chuyển hướng về `/login`).

- **Điều hướng SidebarNavigation & BottomNav**:
  - Phân hệ danh mục menu theo đúng `UserType`:
    - **STAFF (7 mục)**: Tổng quan (`/dashboard`), Chốt kỳ bù trừ (`/settlement`), Sao kê đơn vị (`/statements`), Duyệt bù trừ (`/approvals`), Quản lý nhân viên (`/staff`), Cổng soát vé (`/gate`), Cảnh báo gian lận (`/fraud-alerts`).
    - **PASSENGER (5 mục)**: Vé của tôi (`/tickets`), Thẻ của tôi & QR (`/card`), Ví điện tử (`/wallet`), Lịch sử chuyến đi (`/history`), Hồ sơ cá nhân (`/profile`).
  - Đánh dấu trạng thái `active` theo `pathname` hiện tại.
  - Thanh chân trang `BottomNav` hiển thị 5 mục điều hướng nhanh kèm icon cho hành khách trên màn hình điện thoại di động (< 768px).

- **Bảo vệ tuyến đường ProtectedRoute (`frontend/src/components/layout/ProtectedRoute.tsx`)**:
  - Chuyển hướng người dùng chưa đăng nhập về `/login`.
  - Chuyển hướng người dùng cần đổi mật khẩu (`mustChangePassword`) về `/change-password`.
  - Ngăn chặn nhân viên truy cập trái phép các trang độc quyền của hành khách và ngược lại.
  - Cho phép truy cập chung vào các trang tài khoản (`/profile`, `/change-password`).

- **Trang Hồ sơ cá nhân (`frontend/src/app/(dashboard)/profile/page.tsx`) & Đổi mật khẩu (`change-password/page.tsx`)**:
  - Trang hồ sơ cá nhân đầy đủ thông tin định danh, hiển thị mỗi trường trên 1 dòng riêng biệt (`column={1}`), bảng phím tắt tiện ích và thông tin bảo mật, hỗ trợ kỹ thuật.
  - Trang đổi mật khẩu nhúng form `ChangePasswordForm inAppShell` với bố cục thẻ cài đặt kèm bảng tiêu chuẩn an toàn thông tin và quy tắc mật khẩu.
  - Khắc phục triệt để lỗi xung đột route song song của Next.js Turbopack.

- **Các trang chức năng Placeholder (`PagePlaceholder.tsx`)**:
  - Hiển thị card chuẩn mang tên trang, breadcrumb, tag "Đang phát triển" và mô tả tiến độ cho 10 trang tính năng chưa có nội dung.

---

## 2. List of Staged Files

```text
.vibe/UNI-44/DELIVERY.md
.vibe/UNI-44/PLAN.md
.vibe/UNI-44/SESSION.md
.vibe/UNI-44/SPECS.md
.vibe/UNI-44/TEST.md
frontend/src/app/(auth)/change-password/page.tsx
frontend/src/app/(dashboard)/layout.tsx
frontend/src/app/(dashboard)/approvals/page.tsx
frontend/src/app/(dashboard)/card/page.tsx
frontend/src/app/(dashboard)/change-password/page.tsx
frontend/src/app/(dashboard)/dashboard/page.tsx
frontend/src/app/(dashboard)/fraud-alerts/page.tsx
frontend/src/app/(dashboard)/gate/page.tsx
frontend/src/app/(dashboard)/history/page.tsx
frontend/src/app/(dashboard)/profile/page.tsx
frontend/src/app/(dashboard)/settlement/page.tsx
frontend/src/app/(dashboard)/staff/page.tsx
frontend/src/app/(dashboard)/statements/page.tsx
frontend/src/app/(dashboard)/tickets/page.tsx
frontend/src/app/(dashboard)/wallet/page.tsx
frontend/src/components/LanguageSwitcher.tsx
frontend/src/components/layout/AppHeader.tsx
frontend/src/components/layout/AppShell.tsx
frontend/src/components/layout/BottomNav.tsx
frontend/src/components/layout/PagePlaceholder.tsx
frontend/src/components/layout/ProtectedRoute.tsx
frontend/src/components/layout/SidebarNavigation.tsx
frontend/src/components/layout/navConfig.ts
frontend/src/features/auth/components/ChangePasswordForm.tsx
frontend/src/lib/i18n/dictionaries/en.json
frontend/src/lib/i18n/dictionaries/vi.json
frontend/tests/components/layout/AppHeader.test.tsx
frontend/tests/components/layout/AppShell.test.tsx
frontend/tests/components/layout/BottomNav.test.tsx
frontend/tests/components/layout/PagePlaceholder.test.tsx
frontend/tests/components/layout/ProtectedRoute.test.tsx
frontend/tests/components/layout/SidebarNavigation.test.tsx
frontend/tests/support/setup.ts
frontend/tests/unit/layout/navConfig.test.ts
docs/overview/00-muc-luc.md
docs/overview/chuong-1-co-so/kien/uni-44-khung-giao-dien.md
docs/overview/chuong-2-phan-tich-thiet-ke/kien/uni-44-khung-giao-dien.md
docs/overview/chuong-3-cai-dat-kiem-thu/kien/uni-44-khung-giao-dien.md
```


---

## 3. Commit Message

```text
UNI-44: implement frontend layout dashboard sidebar and header for staff and passenger
```

---

## 4. Deployment and Run Instructions

### Chạy kiểm thử tự động
```bash
cd frontend
npm test
```

### Kiểm tra tĩnh quy ước & tokens
```bash
# Kiểm tra tokens màu sắc thiết kế
node ../.cursor/skills/unipass-design-system/scripts/check-design-tokens.mjs

# Kiểm tra từ điển đa ngôn ngữ i18n
node ../.cursor/skills/unipass-frontend/scripts/check-i18n.mjs

# Kiểm tra type và linter
npx tsc --noEmit
npm run lint
```

### Chạy môi trường phát triển (Dev server)
```bash
cd frontend
npm run dev
# Truy cập http://localhost:3000
```

### Biên dịch ứng dụng sản xuất (Production Build)
```bash
cd frontend
npm run build
```

---

## 5. Environment Variables

Tác vụ không yêu cầu thêm biến môi trường mới. Ứng dụng sử dụng các biến cấu hình hiện có:
- `NEXT_PUBLIC_API_URL`: URL gốc của backend API (mặc định `http://localhost:8080`).
- `NEXT_PUBLIC_DEMO_STAFF_EMAIL_DOMAIN`: Domain gợi ý tài khoản mẫu trên màn hình đăng nhập (ví dụ: `@unipass.local`).

---

## 6. Step 4 Test Results

- **Design Tokens**: `check-design-tokens: OK (54 files)` — 0 vi phạm.
- **i18n Dictionaries**: `check-i18n: OK (184 keys × 2 locales)` — Đồng bộ 100%.
- **Type Check**: `npx tsc --noEmit` — 0 lỗi.
- **Linter**: `npm run lint` — 0 lỗi, 0 cảnh báo.
- **Vitest**: 22/22 test files (110/110 tests) **PASS (100%)**.
  - `navConfig.test.ts`: U1–U4 passed.
  - `ProtectedRoute.test.tsx`: T6–T9 passed.
  - `SidebarNavigation.test.tsx`: T3–T5 passed.
  - `AppHeader.test.tsx`: T1, T2 passed.
  - `BottomNav.test.tsx`: T12 passed.
  - `PagePlaceholder.test.tsx`: T10 passed.
  - `AppShell.test.tsx`: T11 passed.
- **Next.js Build**: Compile thành công 19/19 static routes không lỗi.
