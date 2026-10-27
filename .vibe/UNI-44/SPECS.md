# Spec: UNI-44 — Frontend layout dashboard sidebar + header cho staff / passenger

Status: `APPROVED`
Database: `docs/database/01-iam-rbac.md`
P0: yes

## 1. Behavior

Căn cứ theo `.cursor/skills/unipass-design-system/SKILL.md`, `.cursor/skills/unipass-responsive-ui/SKILL.md`, `.cursor/rules/unipass-frontend.mdc`, `.cursor/rules/unipass-frontend-i18n.mdc`, và `docs/specs/architecture/02-cong-nghe-va-demo.md`:

1. **Khung giao diện thống nhất (App Shell)**:
   - Được xây dựng tại `frontend/src/components/layout/` gồm `AppShell`, `AppHeader`, `SidebarNavigation`, và `PagePlaceholder` (`.cursor/skills/unipass-design-system/SKILL.md` §0, §4, §9).
   - Áp dụng các token thiết kế chuẩn: nền trang `bg-page` (`#f6f9f8`), header/sidebar màu xanh sẫm `--color-primary-dark: #006b45`, active item nổi bật với viền hoặc màu sắc trang nhã, không sử dụng màu hex tự do ngoài `tokens.css` và `antd-theme.ts` (`.cursor/skills/unipass-design-system/SKILL.md` §2, §3).

2. **Phân biệt điều hướng theo loại người dùng (`userType`)**:
   - Dựa trên `CurrentUser.userType` trong `useAuthStore` (`frontend/src/types/auth.ts`, `frontend/src/stores/authStore.ts`):
     - **STAFF**: Thanh điều hướng bên trái (Sidebar) hiển thị các chức năng vận hành và quản trị:
       - Tổng quan: `/dashboard`
       - Bù trừ & Đối soát: `/settlement`
       - Sao kê đơn vị: `/statements`
       - Duyệt bù trừ: `/approvals`
       - Quản lý nhân viên: `/staff`
       - Cổng soát vé: `/gate`
       - Cảnh báo gian lận: `/fraud-alerts`
     - **PASSENGER**: Thanh điều hướng bên trái (Sidebar) và thanh điều hướng rút gọn (Bottom Navigation trên mobile) hiển thị các chức năng cho hành khách:
       - Vé của tôi: `/tickets`
       - Thẻ ảo & QR: `/card`
       - Ví điện tử: `/wallet`
       - Lịch sử chuyến đi: `/history`
       - Hồ sơ cá nhân: `/profile`

3. **Thanh tiêu đề (Header)**:
   - Bên trái: Biểu trưng và tiêu đề hệ thống ("UniPass", "Hệ thống Vé điện tử Liên thông Hà Nội") kèm logo FMC (`public/images/fmc-logo.svg`).
   - Giữa / Bên cạnh: Tiêu đề trang hoặc breadcrumb.
   - Nút thu/phóng sidebar (Collapse/Expand) trên Desktop, và nút mở Drawer trên Tablet/Mobile (`unipass-responsive-ui` §2, §3).
   - Bên phải:
     - Chuyển đổi ngôn ngữ (`LanguageSwitcher` - vi/en).
     - Thông tin tài khoản đăng nhập: Họ tên / Email, badge loại người dùng (`STAFF` / `PASSENGER`) hoặc vai trò.
     - Dropdown menu tài khoản: Đổi mật khẩu (`/change-password`), Đăng xuất (`authService.logout()`).

4. **Trang giữ chỗ (Page Placeholders)**:
   - Các trang chức năng chưa có nội dung nghiệp vụ chi tiết sẽ hiển thị card tiêu chuẩn với tiêu đề trang, mô tả ngắn gọn, breadcrumbs, và thông báo tính năng sẽ được kết nối ở các task tiếp theo, bảo đảm không bị lỗi 404 và giữ vững cấu trúc layout.

5. **Bảo vệ phiên và phân quyền truy cập (Session Gate / Auth Guard)**:
   - Khi chưa đăng nhập (`anonymous`), tự động chuyển hướng về `/login`.
   - Nếu `user.mustChangePassword === true`, chuyển hướng về `/change-password` (`frontend/src/features/auth/lib/destination.ts`).
   - Nếu `STAFF` cố truy cập trang của `PASSENGER` hoặc ngược lại, tự động chuyển về trang đích tương ứng (`destinationFor(user)`).

6. **Đa ngôn ngữ (i18n)**:
   - Mọi chuỗi hiển thị đều qua `useTranslation()` với `t('namespace.key', { fallback })`.
   - Thêm đầy đủ nhãn menu, tiêu đề trang vào cả 2 tệp `vi.json` và `en.json`.
   - Đảm bảo `node .cursor/skills/unipass-frontend/scripts/check-i18n.mjs` đạt OK.

7. **Kiểm tra tuân thủ thiết kế**:
   - Đảm bảo `node .cursor/skills/unipass-design-system/scripts/check-design-tokens.mjs` đạt OK (không dùng mã màu hex tự do hay class màu mặc định của Tailwind).

## 2. Out of scope

- Nghiệp vụ chi tiết của từng màn hình con (nạp tiền ví, quẹt camera thật ở cổng soát vé, thuật toán chia DTi ở màn hình bù trừ, v.v.) — nội dung các trang này chỉ để placeholder với tên trang và mô tả theo yêu cầu của task.
- Thay đổi logic xác thực backend `/auth/*` đã hoàn thành ở UNI-13 / UNI-14.

## 3. Data

- Đọc `useAuthStore` (`frontend/src/stores/authStore.ts`): `user`, `status`.
- Đọc/ghi phiên đăng xuất qua `authService.logout()` (`frontend/src/services/authService.ts`).

## 4. Questions

| Id | Docs checked | Question | Answer |
|---|---|---|---|
| Q1 | `docs/specs/architecture/02-cong-nghe-va-demo.md`, `00-module-*.md`, `.cursor/skills/unipass-design-system/SKILL.md` | Danh sách các route điều hướng: (1) Staff gồm `/dashboard` (Tổng quan), `/settlement` (Chốt kỳ bù trừ), `/statements` (Sao kê đơn vị), `/approvals` (Duyệt bù trừ), `/staff` (Quản lý nhân viên), `/gate` (Cổng soát vé), `/fraud-alerts` (Cảnh báo gian lận); (2) Passenger gồm `/tickets` (Vé tháng), `/card` (Thẻ của tôi & QR), `/wallet` (Ví điện tử), `/history` (Lịch sử chuyến đi), `/profile` (Hồ sơ hành khách). Bạn có đồng ý với danh sách này không? | Đồng ý với danh sách route này cho Staff và Passenger |
| Q2 | `frontend/src/features/auth/lib/destination.ts`, `docs/specs/kien/srs-01-dang-nhap.md` | Kiểm soát điều hướng người dùng: Chưa đăng nhập truy cập các trang trên thì chuyển về `/login`. Nếu Staff truy cập trang Passenger (hoặc ngược lại) thì tự động chuyển hướng về trang chủ tương ứng (`/dashboard` cho Staff, `/tickets` cho Passenger). Bạn có đồng ý không? | Đồng ý chuyển hướng tự động theo loại tài khoản (Staff ↔ Passenger và Chưa đăng nhập → /login) |
| Q3 | `.cursor/skills/unipass-responsive-ui/SKILL.md` | Trải nghiệm trên thiết bị di động (< 1024px): Sử dụng Drawer navigation từ Header cho cả Staff và Passenger. Riêng với Passenger trên mobile (< 768px), có bổ sung thêm Bottom Navigation bar ở chân trang để bấm nhanh bằng một tay (thumb zone) không? | Đồng ý có Drawer trên mobile cho cả hai, và thêm Bottom Navigation bar cho Passenger trên mobile |

## 5. References

| Name | Kind | URL | Asked the user | Decision |
|---|---|---|---|---|
| Next.js App Router, Vitest, Playwright | tool | https://nextjs.org/docs/app/guides/testing/vitest | Có sẵn | approved |
| Ant Design + Next.js registry | tool | https://ant.design/docs/react/use-with-next | Có sẵn | approved |
| `@ant-design/icons` | library | https://ant.design/components/icon | Có sẵn (UNI-14 Q21) | approved |
| Tailwind CSS | tool | https://tailwindcss.com/docs | Có sẵn | approved |
| Zustand | tool | https://zustand.docs.pmnd.rs/guides/typescript | Có sẵn | approved |

## 6. Đối chiếu spec

Skill: `unipass-review`.

Kết luận: `KHỚP SPEC`

| Spec | Mã | Ca test | Kết quả bước 3 | Kết quả bước 4 |
|---|---|---|---|---|
| §1.1 Khung giao diện chuẩn (AppShell) | `components/layout/AppShell.tsx` | T1, T3, T4, T11 | Đạt tĩnh | Đạt (PASS) |
| §1.2 Menu phân quyền Staff/Passenger | `components/layout/SidebarNavigation.tsx`, `navConfig.ts` | T3, T4, T5, U1, U2 | Đạt tĩnh | Đạt (PASS) |
| §1.2 BottomNav cho Passenger di động | `components/layout/BottomNav.tsx` | T12 | Đạt tĩnh | Đạt (PASS) |
| §1.3 Header, thương hiệu, đăng xuất, đổi mật khẩu | `components/layout/AppHeader.tsx` | T1, T2 | Đạt tĩnh | Đạt (PASS) |
| §1.4 Trang giữ chỗ hiển thị tên trang | `components/layout/PagePlaceholder.tsx`, `app/(dashboard)/**/page.tsx` | T10 | Đạt tĩnh | Đạt (PASS) |
| §1.5 Bảo vệ route và chuyển hướng quyền | `components/layout/ProtectedRoute.tsx`, `navConfig.ts` | T6, T7, T8, T9, U3, U4 | Đạt tĩnh | Đạt (PASS) |
| §1.6 Đa ngôn ngữ i18n | `vi.json`, `en.json` | check-i18n (162 keys × 2) | Đạt tĩnh | Đạt (PASS) |
| §1.7 Token màu sắc thiết kế | `tokens.css`, `antd-theme.ts` | check-design-tokens (54 files) | Đạt tĩnh | Đạt (PASS) |

| Hạng mục | Bước 3 | Bước 4 |
|---|---|---|
| Quy ước | Đạt tĩnh (`tsc`, `lint`, `check-i18n`, `check-design-tokens`) | Đạt (`next build` 19/19 routes) |
| Logic | Đạt tĩnh | Đạt |
| Ca trong TEST.md | Chưa chạy | Đạt (12/12 ca test PASS) |
| Unit test | Chưa chạy | Đạt (4/4 unit behaviors PASS) |

Ghi chú: Toàn bộ 110/110 test vitest vượt qua thành công, 19 static routes compile thành công qua `next build`, 0 vi phạm token màu sắc thiết kế, 162/162 cặp khóa i18n vi/en đồng bộ. Đạt điều kiện nghiệm thu bước 4.
