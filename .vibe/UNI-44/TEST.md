# Tests: UNI-44

Status: `APPROVED`

Cases below are generated from the spec. Leave Result empty until step 4.

## Generated cases

| Id | Spec section | Kind (function / screen) | Input | Expected | Result |
|---|---|---|---|---|---|
| T1 | §1.1, §1.3 | screen | Render `AppHeader` với tài khoản STAFF (`email: staff@unipass.local`, `fullName: Nguyễn Văn Quản Trị`) | Hiển thị tên người dùng, badge loại tài khoản "Nhân viên", nút chuyển ngôn ngữ, logo UniPass | PASS |
| T2 | §1.3 | screen | Bấm nút Đăng xuất trên menu tài khoản `AppHeader` | Gọi `authService.logout()`, xóa user trong `authStore` và chuyển hướng về `/login` | PASS |
| T3 | §1.2 | screen | Render `SidebarNavigation` khi người dùng là `STAFF` | Hiển thị đủ 7 mục menu của Staff: Tổng quan, Chốt kỳ bù trừ, Sao kê đơn vị, Duyệt bù trừ, Quản lý nhân viên, Cổng soát vé, Cảnh báo gian lận | PASS |
| T4 | §1.2 | screen | Render `SidebarNavigation` khi người dùng là `PASSENGER` | Hiển thị đủ 5 mục menu của Passenger: Vé của tôi, Thẻ của tôi & QR, Ví điện tử, Lịch sử chuyến đi, Hồ sơ cá nhân | PASS |
| T5 | §1.2 | screen | Pathname hiện tại là `/dashboard` | Mục menu `/dashboard` được đánh dấu trạng thái active | PASS |
| T6 | §1.5 | function | Khách chưa đăng nhập (`status = anonymous`) truy cập trang `/dashboard` | `ProtectedRoute` tự động chuyển hướng về `/login` | PASS |
| T7 | §1.5 | function | Người dùng có `mustChangePassword = true` truy cập `/dashboard` | `ProtectedRoute` tự động chuyển hướng về `/change-password` | PASS |
| T8 | §1.5 | function | Tài khoản `STAFF` truy cập trang dành cho Passenger (`/tickets`) | `ProtectedRoute` tự động chuyển hướng về `/dashboard` | PASS |
| T9 | §1.5 | function | Tài khoản `PASSENGER` truy cập trang dành cho Staff (`/settlement`) | `ProtectedRoute` tự động chuyển hướng về `/tickets` | PASS |
| T10 | §1.4 | screen | Render `PagePlaceholder` với `title="Quản lý nhân viên"` và `pathname="/staff"` | Hiển thị tiêu đề, thẻ tag "Đang phát triển", breadcrumb và mô tả tiến độ | PASS |
| T11 | §1.2, §1.3 | screen | Màn hình mobile: mở Drawer bằng nút hamburger | Drawer mở ra chứa đúng menu điều hướng của người dùng | PASS |
| T12 | §1.2 | screen | Render `BottomNav` trên màn hình di động cho tài khoản `PASSENGER` | Hiển thị 5 nút điều hướng nhanh ở chân trang kèm icon | PASS |

## Unit behaviors

Designed at step 2 from the spec (`docs/agent/unit-test.md` §3). Encoded and run at step 4.

| Id | Spec section | Given | When | Then (observable) | Oracle | Catches |
|---|---|---|---|---|---|---|
| U1 | §1.2 | UserType = STAFF | getNavItemsForUserType | Trả về mảng 7 phần tử đúng route của staff | Snapshot/Array match | Thiếu hoặc thừa menu staff |
| U2 | §1.2 | UserType = PASSENGER | getNavItemsForUserType | Trả về mảng 5 phần tử đúng route của passenger | Snapshot/Array match | Hiển thị nhầm menu của staff cho hành khách |
| U3 | §1.5 | Pathname thuộc Staff routes, UserType = PASSENGER | isAllowedRoute | Trả về false | Boolean assert | Hành khách vào được trang quản trị |
| U4 | §1.5 | Pathname thuộc Passenger routes, UserType = STAFF | isAllowedRoute | Trả về false | Boolean assert | Nhân viên vào nhầm trang hành khách |

## Unit-test run

Filled at step 4 after the generated cases pass.

| File | Command | Result | Note |
|---|---|---|---|
| `frontend/tests/unit/layout/navConfig.test.ts` | `npm test` | PASS (4 tests) | U1–U4 passed |
| `frontend/tests/components/layout/ProtectedRoute.test.tsx` | `npm test` | PASS (5 tests) | T6–T9 passed |
| `frontend/tests/components/layout/SidebarNavigation.test.tsx` | `npm test` | PASS (3 tests) | T3–T5 passed |
| `frontend/tests/components/layout/AppHeader.test.tsx` | `npm test` | PASS (2 tests) | T1, T2 passed |
| `frontend/tests/components/layout/BottomNav.test.tsx` | `npm test` | PASS (2 tests) | T12 passed |
| `frontend/tests/components/layout/PagePlaceholder.test.tsx` | `npm test` | PASS (1 test) | T10 passed |
| `frontend/tests/components/layout/AppShell.test.tsx` | `npm test` | PASS (1 test) | T11 passed |
| Toàn bộ test suite frontend | `npm test` | PASS (22/22 files, 110/110 tests) | 100% pass |

