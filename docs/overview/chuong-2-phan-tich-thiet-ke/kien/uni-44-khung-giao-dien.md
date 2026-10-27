Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-44
Nguồn tham chiếu: `.vibe/UNI-44/SPECS.md`, `.vibe/UNI-44/PLAN.md`, `frontend/src/components/layout/navConfig.ts`

# Chương 2 — Phân tích và thiết kế khung giao diện và điều hướng

## 2.1. Yêu cầu chức năng

### 2.1.1. Phân hệ Nhân viên vận hành (Staff)
- Màn hình desktop (≥ 1024px): Sidebar cố định bên trái nền xanh đậm (`--color-primary-dark`), có thể thu gọn (collapsed width = 80px) hoặc mở rộng (width = 240px). Nút điều khiển thu gọn đặt ở góc trên bên phải của sidebar và trên AppHeader.
- Danh mục menu 7 mục:
  1. Tổng quan (`/dashboard`): Thống kê vận hành tổng thể.
  2. Chốt kỳ bù trừ (`/settlement`): Khởi tạo và theo dõi kỳ đối soát.
  3. Sao kê đơn vị (`/statements`): Chi tiết phân bổ doanh thu nhà vận hành.
  4. Duyệt bù trừ (`/approvals`): Quy trình phê duyệt DTi hai cấp.
  5. Quản lý nhân viên (`/staff`): Quản trị tài khoản và phân quyền.
  6. Cổng soát vé (`/gate`): Giám sát trạng thái cổng vào/ra.
  7. Cảnh báo gian lận (`/fraud-alerts`): Phát hiện quẹt thẻ bất thường.

### 2.1.2. Phân hệ Hành khách (Passenger)
- Danh mục menu 5 mục:
  1. Vé của tôi (`/tickets`): Danh sách vé lượt và vé tháng liên thông.
  2. Thẻ của tôi & QR (`/card`): Quản lý thẻ vật lý NFC và mã QR động (đổi mỗi 30s).
  3. Ví điện tử (`/wallet`): Số dư tài khoản, nạp tiền ví.
  4. Lịch sử chuyến đi (`/history`): Nhật ký hành trình quẹt thẻ trên tuyến buýt/metro.
  5. Hồ sơ cá nhân (`/profile`): Chi tiết thông tin định danh và an toàn tài khoản.
- Trên thiết bị di động (< 768px): Hiển thị thanh BottomNav cố định ở đáy màn hình với 5 biểu tượng chạm nhanh kèm safe-area.

### 2.1.3. Thành phần dùng chung (AppHeader, Profile, Change Password)
- Thanh AppHeader: Logo FMC, nhãn UniPass, nút chuyển ngôn ngữ pill `VI/EN`, nút thông báo, nút menu người dùng (Avatar + Tên hiển thị + dropdown).
- Dropdown tài khoản: Truy cập Hồ sơ cá nhân (`/profile`), Đổi mật khẩu (`/change-password`), Đăng xuất.
- Trang Hồ sơ cá nhân (`/profile`): Bố cục full layout, hiển thị mỗi trường trên một dòng độc lập (`column={1}`), bảng phím tắt liên quan và thông tin hỗ trợ kỹ thuật.
- Trang Đổi mật khẩu (`/change-password`): Bố cục 2 cột gồm form đổi mật khẩu nhúng sạch sẽ và bảng tiêu chuẩn an toàn thông tin kèm 5 quy tắc mật khẩu.

## 2.2. Xác định yêu cầu

### 2.2.1. Quy tắc nghiệp vụ và điều hướng (Business Rules)

| Quy tắc | Hành vi trên giao diện | Căn cứ |
|---|---|---|
| Khách vãng lai | Chưa đăng nhập (`status = anonymous`) vào bất kỳ route dashboard nào đều bị chuyển hướng về `/login` | SRS-01 §1.5, SPECS Q1 |
| Buộc đổi mật khẩu | Tài khoản có cờ `mustChangePassword = true` bị giới hạn, tự động chuyển về `/change-password` | SRS-01 UP-IAM-23, Q19 |
| Phân quyền route | Nhân viên không truy cập được trang độc quyền của hành khách (`/tickets`, `/card`, `/wallet`, `/history`); hành khách không truy cập được trang của nhân viên (`/settlement`, `/approvals`...) | SPECS §1.5, Q2 |
| Trang tài khoản dùng chung | Cả Staff và Passenger đều được phép truy cập `/profile` và `/change-password` | SPECS §1.3, Q2 |
| Trang chưa hoàn thiện | Hiển thị component `PagePlaceholder` với tên trang, breadcrumb và tag "Đang phát triển" | SPECS §1.4, Q3 |
| Thiết kế nút thu gọn | Nút thu gọn sidebar dạng nút tròn Ant Design đặt tại góc trên bên phải của sidebar | Yêu cầu người dùng |

### 2.2.2. Yêu cầu phi chức năng (Non-functional Requirements)
- Responsive: Tương thích hoàn hảo trên Desktop (≥ 1024px), Tablet (768–1023px) và Mobile (360–440px).
- Chuẩn giao diện: 100% sử dụng design tokens từ `tokens.css`, không dùng mã màu hex thô.
- Đa ngôn ngữ: Tất cả nhãn menu, tooltip, thông báo và tiêu đề đều hỗ trợ đồng thời tiếng Việt và tiếng Anh.

## 2.3. Phân tích tĩnh và động

### 2.3.1. Sơ đồ phân cấp thành phần (Component Hierarchy)

```mermaid
graph TD
  App[Dashboard Layout] --> PR[ProtectedRoute]
  PR --> AS[AppShell]
  AS --> AH[AppHeader]
  AS --> SD[Layout.Sider Desktop]
  AS --> DR[Drawer Mobile]
  AS --> CT[Layout.Content]
  AS --> BN[BottomNav Mobile Passenger]

  AH --> LS[LanguageSwitcher]
  AH --> NT[Notification Button]
  AH --> UD[User Dropdown Menu]
  UD --> PF[Link /profile]
  UD --> CP[Link /change-password]
  UD --> LO[Logout Action]

  SD --> SN1[SidebarNavigation]
  DR --> SN2[SidebarNavigation]
  CT --> Pages[13 Dashboard Pages / Placeholders]
```

### 2.3.2. Sơ đồ luồng kiểm soát truy cập (Access Control Sequence)

```mermaid
sequenceDiagram
  autonumber
  actor User as Người dùng
  participant Router as Next.js App Router
  participant PR as ProtectedRoute
  participant Store as AuthStore
  participant Shell as AppShell

  User->>Router: Truy cập URL /dashboard
  Router->>PR: Render layout dashboard
  PR->>Store: Kiểm tra auth status & UserType
  alt Chưa đăng nhập
    PR-->>Router: Chuyển hướng /login
  else Yêu cầu đổi mật khẩu
    PR-->>Router: Chuyển hướng /change-password
  else Sai quyền truy cập (Staff vào /tickets hoặc ngược lại)
    PR-->>Router: Chuyển hướng về trang chủ mặc định (dashboard/tickets)
  else Hợp lệ
    PR->>Shell: Render AppShell (Header + Sidebar + Content)
  end
```

Kết đoạn: Thiết kế kiến trúc phân tầng của UNI-44 đảm bảo tính phân ly độc lập, bảo mật định tuyến chặt chẽ và khả năng thích ứng linh hoạt trên mọi loại thiết bị.
