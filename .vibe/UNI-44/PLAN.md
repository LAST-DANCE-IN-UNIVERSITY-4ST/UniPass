# Plan: UNI-44 — Frontend layout dashboard sidebar + header cho staff / passenger

Khung giao diện thống nhất (App Shell) gồm Header, Sidebar (và Drawer/BottomNav trên mobile) theo đúng `unipass-design-system` và `unipass-responsive-ui`, phân hệ theo vai trò người dùng (Staff vs Passenger), kèm các trang placeholder mang tên trang cho các tính năng chưa có nội dung.

## Framework

- **Next.js 16 (App Router)** với TypeScript strict.
- **Ant Design** (interactive controls, icons, dropdown, drawer).
- **Tailwind CSS v4** (layout, responsive, spacing, safe area).
- **Zustand** (`useAuthStore`).
- **i18n** (`vi`/`en`, default `vi`).

## Functions & Components

### 1. Layout components (`frontend/src/components/layout/`)
- `AppHeader`: Header chung chứa logo FMC + thương hiệu UniPass, tiêu đề/breadcrumb, nút toggle sidebar/drawer, LanguageSwitcher, thông tin tài khoản và menu dropdown (đổi mật khẩu, đăng xuất).
- `SidebarNavigation`: Menu sidebar dành riêng cho STAFF và PASSENGER, hiển thị icon và nhãn tiếng Việt/tiếng Anh, đánh dấu active item theo pathname hiện tại.
- `BottomNav`: Thanh điều hướng chân trang cho PASSENGER trên smartphone (< 768px).
- `AppShell`: Container kết hợp Header, Sidebar, BottomNav, Drawer mobile và phần Content chính.
- `ProtectedRoute`: Component bảo vệ quyền truy cập theo phiên và loại tài khoản (chưa đăng nhập về `/login`, Staff vào trang Passenger hoặc ngược lại thì redirect về trang chủ tương ứng).
- `PagePlaceholder`: Card giao diện chuẩn hiển thị tên trang, breadcrumb, tag "Đang phát triển" và mô tả tính năng.

### 2. Page routes (`frontend/src/app/(dashboard)/`)
- `layout.tsx`: Layout bọc `ProtectedRoute` và `AppShell`.
- Staff pages:
  - `/dashboard`: Tổng quan (`nav.dashboard`)
  - `/settlement`: Chốt kỳ bù trừ (`nav.settlement`)
  - `/statements`: Sao kê đơn vị (`nav.statements`)
  - `/approvals`: Duyệt bù trừ (`nav.approvals`)
  - `/staff`: Quản lý nhân viên (`nav.staff`)
  - `/gate`: Cổng soát vé (`nav.gate`)
  - `/fraud-alerts`: Cảnh báo gian lận (`nav.fraudAlerts`)
- Passenger pages:
  - `/tickets`: Vé của tôi & Mua vé (`nav.tickets`)
  - `/card`: Thẻ của tôi & QR (`nav.myCard`)
  - `/wallet`: Ví điện tử (`nav.wallet`)
  - `/history`: Lịch sử chuyến đi (`nav.history`)
  - `/profile`: Hồ sơ cá nhân (`nav.profile`)

### 3. Dictionaries
- `frontend/src/lib/i18n/dictionaries/vi.json`
- `frontend/src/lib/i18n/dictionaries/en.json`

## Files to change / create

```text
frontend/
  src/
    components/
      layout/
        AppHeader.tsx
        SidebarNavigation.tsx
        BottomNav.tsx
        AppShell.tsx
        ProtectedRoute.tsx
        PagePlaceholder.tsx
    app/
      (dashboard)/
        layout.tsx
        dashboard/page.tsx
        settlement/page.tsx
        statements/page.tsx
        approvals/page.tsx
        staff/page.tsx
        gate/page.tsx
        fraud-alerts/page.tsx
        tickets/page.tsx
        card/page.tsx
        wallet/page.tsx
        history/page.tsx
        profile/page.tsx
    lib/
      i18n/
        dictionaries/
          vi.json
          en.json
  tests/
    components/
      layout/
        AppHeader.test.tsx
        SidebarNavigation.test.tsx
        ProtectedRoute.test.tsx
        PagePlaceholder.test.tsx
```

## Test command

```bash
npm test
npm run lint
node .cursor/skills/unipass-frontend/scripts/check-i18n.mjs
node .cursor/skills/unipass-design-system/scripts/check-design-tokens.mjs
```
