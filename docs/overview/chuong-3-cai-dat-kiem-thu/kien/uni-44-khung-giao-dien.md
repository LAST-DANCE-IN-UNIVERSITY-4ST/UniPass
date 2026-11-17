Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-44
Nguồn tham chiếu: Đặc tả nhiệm vụ khung giao diện, mục 6 [.vibe/UNI-44/SPECS.md]; Kế hoạch cài đặt [.vibe/UNI-44/PLAN.md]; Bản ghi kết quả kiểm thử [.vibe/UNI-44/TEST.md]; Bản ghi giao hàng [.vibe/UNI-44/DELIVERY.md]

# Chương 3 — Cài đặt và thử nghiệm khung giao diện và điều hướng

Chương này nêu cách cài đặt khung giao diện, các màn hình, kết quả kiểm thử ngày 27/10/2026 và các giới hạn. Nhiệm vụ không đổi máy chủ và cơ sở dữ liệu [1].

## 3.1. Cách triển khai

Khung được cài đặt hoàn toàn ở phía giao diện, viết bằng Next.js 16 (App Router) và TypeScript ở chế độ nghiêm ngặt, dùng Ant Design cho thanh bên, ngăn kéo, nút và menu, Tailwind CSS 4 cho bố cục và kích thước màn hình, Zustand cho trạng thái đăng nhập, và hai bộ từ điển vi, en [2].

Các thành phần của khung gồm: vỏ khung ghép thanh bên có thể thu gọn (rộng 240 pixel, thu gọn còn 80 pixel), vùng nội dung, ngăn kéo và thanh điều hướng cuối màn hình; thanh tiêu đề với biểu trưng, nút đổi ngôn ngữ, nút chuông thông báo và menu tài khoản; danh mục điều hướng theo loại tài khoản kèm đánh dấu mục đang mở; thanh điều hướng cuối màn hình 5 nút cho hành khách trên điện thoại; thành phần bảo vệ trang; và thẻ giữ chỗ [3][4]. Danh mục điều hướng và hàm kiểm tra đường dẫn được phép nằm trong một tệp cấu hình riêng, để danh mục và quyền truy cập cùng một nguồn [3].

Trang hồ sơ cá nhân dùng chiều rộng đầy đủ, hiển thị mỗi trường định danh trên một dòng [3]. Trang đổi mật khẩu được đặt trong nhóm trang của khung thay vì nhóm trang xác thực, nhằm tránh xung đột hai đường dẫn trùng tên khi dựng bằng Next.js [3]. Form đổi mật khẩu được nhúng vào khung và ẩn các nút thừa như đổi ngôn ngữ và đăng xuất lần hai [3].

Phía máy chủ và cơ sở dữ liệu không đổi: khung dùng phiên đăng nhập và các lời gọi của chức năng đăng nhập [1].

## 3.2. Giao diện và giao tiếp

Bảng 3.1. Các trang trong khung giao diện

| Đường dẫn | Dành cho | Nội dung |
|---|---|---|
| /dashboard, /settlement, /statements, /approvals, /staff, /gate, /fraud-alerts | Nhân viên | Bảy mục của danh mục nhân viên; chưa có nội dung nghiệp vụ thì hiện thẻ giữ chỗ [3][5] |
| /tickets, /card, /wallet, /history | Hành khách | Bốn mục của danh mục hành khách; chưa có nội dung nghiệp vụ thì hiện thẻ giữ chỗ [3][5] |
| /profile | Cả hai nhóm | Hồ sơ cá nhân, mỗi trường định danh một dòng [3] |
| /change-password | Cả hai nhóm | Đổi mật khẩu trong khung, kèm bảng quy tắc mật khẩu [3] |

Khung chỉ gọi máy chủ một lần, khi đăng xuất.

Bảng 3.2. Lời gọi từ khung đến máy chủ

| Mục đích | Cách gọi | Ai được gọi |
|---|---|---|
| Đăng xuất: kết thúc phiên ở máy chủ rồi chuyển về trang đăng nhập | POST /auth/logout | Máy chủ |

Nguồn của bảng: phần dữ liệu của đặc tả khung giao diện [6]. Ảnh chụp màn hình do người phụ trách chèn khi dán vào đồ án; spec không nêu ảnh nào.

## 3.3. Kiểm thử

Các ca kiểm thử được sinh từ đặc tả: 12 ca kịch bản (T1 đến T12) và 4 ca đơn vị (U1 đến U4), chạy bằng Vitest, Testing Library và jsdom với lệnh chạy bộ test của giao diện [7]. Nhật ký làm việc ghi lần chạy ngày 27/10/2026 [8]. Spec không nêu hệ điều hành và phiên bản công cụ của lần chạy.

Bảng 3.3. Kết quả kiểm thử khung giao diện (chạy ngày 27/10/2026)

| Tình huống (mã ca) | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Dựng thanh tiêu đề với tài khoản nhân viên (T1) | Hiện tên người dùng, nhãn "Nhân viên", nút đổi ngôn ngữ, biểu trưng | Đặc tả, mục 1.1 và 1.3 [6] | Đạt (PASS) | Đạt |
| Bấm đăng xuất trong menu tài khoản (T2) | Gọi máy chủ đăng xuất, xóa người dùng trong kho trạng thái, chuyển về trang đăng nhập | Đặc tả, mục 1.3 [6] | Đạt (PASS) | Đạt |
| Dựng danh mục cho nhân viên (T3) | Hiện đủ 7 mục | Đặc tả, mục 1.2 [6] | Đạt (PASS) | Đạt |
| Dựng danh mục cho hành khách (T4) | Hiện đủ 5 mục | Đặc tả, mục 1.2 [6] | Đạt (PASS) | Đạt |
| Đường dẫn hiện tại là trang tổng quan (T5) | Mục tổng quan được đánh dấu đang mở | Đặc tả, mục 1.2 [6] | Đạt (PASS) | Đạt |
| Khách chưa đăng nhập mở trang tổng quan (T6) | Chuyển về trang đăng nhập | Đặc tả, mục 1.5 [6] | Đạt (PASS) | Đạt |
| Tài khoản bị buộc đổi mật khẩu mở trang tổng quan (T7) | Chuyển về trang đổi mật khẩu | Đặc tả, mục 1.5 [6] | Đạt (PASS) | Đạt |
| Nhân viên mở trang vé của hành khách (T8) | Chuyển về trang tổng quan | Đặc tả, mục 1.5 [6] | Đạt (PASS) | Đạt |
| Hành khách mở trang bù trừ của nhân viên (T9) | Chuyển về trang vé | Đặc tả, mục 1.5 [6] | Đạt (PASS) | Đạt |
| Dựng thẻ giữ chỗ cho trang quản lý nhân viên (T10) | Hiện tiêu đề, nhãn "Đang phát triển", đường dẫn phân cấp và mô tả tiến độ | Đặc tả, mục 1.4 [6] | Đạt (PASS) | Đạt |
| Mở ngăn kéo trên điện thoại bằng nút ba gạch (T11) | Ngăn kéo mở, chứa đúng menu của người dùng | Đặc tả, mục 1.2 và 1.3 [6] | Đạt (PASS) | Đạt |
| Dựng thanh điều hướng cuối màn hình cho hành khách trên điện thoại (T12) | Hiện 5 nút điều hướng nhanh kèm biểu tượng | Đặc tả, mục 1.2 [6] | Đạt (PASS) | Đạt |
| Lấy danh mục của nhân viên (U1) | Trả về đúng 7 đường dẫn của nhân viên | Đặc tả, mục 1.2 [6] | Đạt (PASS) | Đạt |
| Lấy danh mục của hành khách (U2) | Trả về đúng 5 đường dẫn của hành khách | Đặc tả, mục 1.2 [6] | Đạt (PASS) | Đạt |
| Hành khách kiểm tra quyền vào các trang của nhân viên (U3) | Bị từ chối | Đặc tả, mục 1.5 [6] | Đạt (PASS) | Đạt |
| Nhân viên kiểm tra quyền vào các trang độc quyền của hành khách (U4) | Bị từ chối | Đặc tả, mục 1.5 [6] | Đạt (PASS) | Đạt |

Tổng kết: 12 ca kịch bản và 4 ca đơn vị đều đạt; toàn bộ bộ test của giao diện đạt 110 trên 110 test trong 22 tệp; không ca nào không đạt hay chưa chạy [7][8].

Các kiểm tra tĩnh sau lần chỉnh giao diện cuối: kiểm tra màu theo bộ màu đạt cho 54 tệp, không vi phạm; kiểm tra từ điển đạt với 184 khóa cho mỗi ngôn ngữ; kiểm tra kiểu của TypeScript không lỗi; kiểm tra mã không lỗi và không cảnh báo; bản dựng sản xuất biên dịch thành công 19 trên 19 đường dẫn tĩnh [8][3].

## 3.4. Kết quả đối chiếu với đặc tả

Mục tiêu 1, mỗi nhóm thấy đúng danh mục: đạt, theo T3, T4, U1 và U2 [7].

Mục tiêu 2, chuyển trang đúng nơi: đạt, theo T6 đến T9, U3 và U4 [7].

Mục tiêu 3, khung dùng được trên máy tính và điện thoại: đạt ở phần kiểm thử tự động, theo T11 và T12. Bản ghi kiểm thử không có ca nào đo thanh bên thu gọn trên máy tính, nên mục tiêu này chỉ đạt đối với ngăn kéo và thanh điều hướng cuối màn hình [7].

Mục tiêu 4, đủ hai ngôn ngữ và đúng bộ màu: đạt, theo kiểm tra từ điển và kiểm tra bộ màu [8].

Bản ghi kiểm thử kết luận khung khớp đặc tả [7].

## 3.5. Giới hạn

- Các màn hình con chỉ là trang giữ chỗ; nội dung nghiệp vụ thuộc các nhiệm vụ sau [1].
- Chức năng của nút chuông thông báo trên thanh tiêu đề chưa có đặc tả. Spec không nêu phần này.
- Ba mục của danh mục có tên chưa thống nhất giữa các phần của đặc tả, như nêu ở mục 2.5 [6].
- Kiểm tra thu gọn thanh bên trên máy tính chưa có ca kiểm thử tự động [7].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Vỏ khung | AppShell | frontend/src/components/layout/AppShell.tsx |
| Thanh tiêu đề | AppHeader | frontend/src/components/layout/AppHeader.tsx |
| Danh mục điều hướng theo loại tài khoản | SidebarNavigation | frontend/src/components/layout/SidebarNavigation.tsx |
| Thanh điều hướng cuối màn hình | BottomNav | frontend/src/components/layout/BottomNav.tsx |
| Bảo vệ trang theo phiên và loại tài khoản | ProtectedRoute | frontend/src/components/layout/ProtectedRoute.tsx |
| Thẻ giữ chỗ | PagePlaceholder | frontend/src/components/layout/PagePlaceholder.tsx |
| Cấu hình danh mục và kiểm tra đường dẫn được phép | navConfig, isAllowedRoute, getNavItemsForUserType | frontend/src/components/layout/navConfig.ts |
| Nhóm trang của khung | (dashboard) | frontend/src/app/(dashboard)/layout.tsx |
| Trang hồ sơ cá nhân | profile | frontend/src/app/(dashboard)/profile/page.tsx |
| Trang đổi mật khẩu trong khung | change-password | frontend/src/app/(dashboard)/change-password/page.tsx |
| Từ điển ngôn ngữ | vi.json, en.json | frontend/src/lib/i18n/dictionaries/ |

**Kết đoạn.** Mục 3.1 đến 3.6 nêu cách cài đặt khung giao diện, các trang và lời gọi duy nhất, kết quả 12 ca kịch bản, 4 ca đơn vị và các kiểm tra tĩnh, đối chiếu bốn mục tiêu, giới hạn và bảng tên trong mã.

## Tài liệu tham chiếu

[1] Đặc tả nhiệm vụ khung giao diện, mục 2 (ngoài phạm vi, không đổi xác thực máy chủ). (.vibe/UNI-44/SPECS.md)
[2] Kế hoạch cài đặt khung giao diện, mục Framework. (.vibe/UNI-44/PLAN.md)
[3] Bản ghi giao hàng của nhiệm vụ khung giao diện, mục 1 và mục 6. (.vibe/UNI-44/DELIVERY.md)
[4] Kế hoạch cài đặt khung giao diện, mục Functions and Components (danh sách thành phần). (.vibe/UNI-44/PLAN.md)
[5] Kế hoạch cài đặt khung giao diện, mục Page routes (các đường dẫn theo loại tài khoản). (.vibe/UNI-44/PLAN.md)
[6] Đặc tả nhiệm vụ khung giao diện, mục 1 (mục 1.1 đến 1.7) và mục 3 (dữ liệu). (.vibe/UNI-44/SPECS.md)
[7] Bản ghi kết quả kiểm thử khung giao diện: 12 ca kịch bản, 4 ca đơn vị, toàn bộ bộ test 110 trên 110 đạt. (.vibe/UNI-44/TEST.md)
[8] Nhật ký làm việc của nhiệm vụ khung giao diện, các dòng ngày 27/10/2026 ghi kết quả bước kiểm thử. (.vibe/UNI-44/SESSION.md)
