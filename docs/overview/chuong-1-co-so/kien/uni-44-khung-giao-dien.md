Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-44
Nguồn tham chiếu: `.vibe/UNI-44/SPECS.md`, `.vibe/UNI-44/PLAN.md`, `docs/specs/kien/srs-01-dang-nhap.md` v0.5, `.cursor/rules/unipass-frontend.mdc`, `.cursor/skills/unipass-design-system/SKILL.md`

# Chương 1 — Cơ sở xây dựng khung giao diện chính (App Shell) và điều hướng phân quyền

Phần này trình bày cơ sở xây dựng khung giao diện hợp nhất (App Shell) trên nền tảng website Next.js, phân hệ vai trò giữa nhân viên quản trị/vận hành (Staff) và người dân/hành khách (Passenger), các tiêu chuẩn thiết kế theo quy chuẩn giao thông công cộng Hà Nội và công nghệ được sử dụng.

## 1.1. Khảo sát

### 1.1.1. Căn cứ trong nước
Theo Quyết định số 3680/QĐ-UBND của UBND TP Hà Nội và đề án phát triển giao thông thông minh, hệ thống vé điện tử liên thông yêu cầu một cổng thông tin và bảng điều khiển trực quan thống nhất:
- Phân tách rõ ràng giữa phân hệ quản trị/vận hành (cán bộ Sở Giao thông Vận tải, nhân viên Trung tâm QL&ĐH Giao thông, nhân viên nhà xe/nhà ga) và phân hệ dịch vụ công dân (hành khách đi buýt, đường sắt đô thị).
- Quy chuẩn nhận diện thương hiệu công cộng thành phố: Màu sắc chủ đạo là xanh lá đậm (`#006b45`) và xanh lá tươi (`#07965f`) đại diện cho giao thông xanh, biểu trưng FMC, font chữ rõ ràng, thanh thoát, phù hợp với mọi lứa tuổi người dân.

### 1.1.2. Tham khảo quốc tế
Hệ thống Octopus (Hồng Kông) và EZ-Link (Singapore) đều tổ chức cổng điện tử theo mô hình App Shell:
- Thanh điều hướng trên cùng (AppHeader) cố định định danh người dùng, thông báo và hỗ trợ đa ngôn ngữ.
- Thanh bên (Sidebar) hiển thị danh mục nghiệp vụ có khả năng thu gọn (collapsible) để tối ưu không gian hiển thị bảng biểu số liệu.
- Màn hình di động tự động chuyển sang thanh điều hướng chân trang (Bottom Navigation) với các thao tác chạm nhanh dưới ngón tay cái.

## 1.2. Mô tả bài toán
Giao diện đăng nhập (UNI-14) đã xử lý xong cổng xác thực người dùng. Sau khi đăng nhập thành công:
- **Nhân viên (Staff)** được chuyển hướng tới `/dashboard`, cần một menu quản trị 7 chức năng: Tổng quan, Chốt kỳ bù trừ, Sao kê đơn vị, Duyệt bù trừ, Quản lý nhân viên, Cổng soát vé, Cảnh báo gian lận.
- **Hành khách (Passenger)** được chuyển hướng tới `/tickets`, cần menu dịch vụ cá nhân 5 chức năng: Vé của tôi, Thẻ của tôi & QR, Ví điện tử, Lịch sử chuyến đi, Hồ sơ cá nhân.
- Các chức năng chưa hoàn thiện cần có trang giữ chỗ (Placeholder) chuẩn mực với thông báo trạng thái "Đang phát triển" để không làm gián đoạn trải nghiệm người dùng.
- Header tích hợp sẵn chuyển đổi ngôn ngữ Việt/Anh (`vi`/`en`), hiển thị avatar và họ tên rút gọn, mục truy cập nhanh vào Hồ sơ cá nhân (`/profile`), Đổi mật khẩu (`/change-password`) và Đăng xuất phiên an toàn.
- Bảo vệ định tuyến (`ProtectedRoute`): Tự động phát hiện phiên hết hạn đưa về `/login`, yêu cầu đổi mật khẩu đưa về `/change-password`, ngăn chặn nhân viên truy cập nhầm trang hành khách hoặc hành khách tò mò truy cập trang đối soát nghiệp vụ.

## 1.3. Tính cấp thiết
- Nếu không có khung App Shell chuẩn, các màn hình nghiệp vụ tiếp theo (ví dụ: màn hình đối soát bù trừ DTi của Kiên, màn hình thẻ/vé của Tuấn Anh, màn hình giám sát của Bảo) sẽ bị phân mảnh, thiếu đồng bộ về điều hướng, layout và phong cách giao diện.
- Đảm bảo tính bảo mật và trải nghiệm người dùng: Kiểm soát phân quyền phân hệ ngay từ phía giao diện, hỗ trợ chuyển đổi giao diện mượt mà giữa máy tính làm việc tại trung tâm điều hành và điện thoại thông minh của hành khách.

## 1.4. Công nghệ
- **Next.js 16.4.3 (App Router)** và **TypeScript (Strict mode)**: Tổ chức layout lồng ghép theo nhóm route `(dashboard)` và `(auth)`.
- **Ant Design 5 & 6**: Sử dụng các thành phần chuẩn hóa như `Layout.Sider`, `Button`, `Avatar`, `Dropdown`, `Tooltip`, `Drawer`, `Breadcrumb`, `Descriptions`, `Tag`, `@ant-design/icons`.
- **Tailwind CSS v4 & Hệ thống Design Tokens**: Tích hợp biến màu CSS semantic (`--color-primary`, `--color-page`, `--color-surface`, `--color-border`), tuyệt đối không dùng mã màu hex cứng.
- **Zustand Store**: Theo dõi trạng thái phiên đăng nhập (`authStore`).
- **i18n Context**: Chuyển đổi ngôn ngữ thời gian thực trên toàn bộ header, sidebar, nhãn điều hướng và thông tin hồ sơ.

Kết đoạn: UNI-44 thiết lập bộ khung giao diện App Shell và định tuyến chuẩn mực, làm nền tảng vững chắc cho toàn bộ các màn hình chức năng nghiệp vụ của hệ thống UniPass.
