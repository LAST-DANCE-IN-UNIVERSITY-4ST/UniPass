Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-51
Nguồn tham chiếu: `.vibe/UNI-51/SPECS.md`, `PageResponse.java`, UNI-50 FE

# Chương 1 — Cơ sở: Tìm kiếm và phân trang danh mục mạng

## 1.1 Khảo sát
UNI-15 trả full list; seed nhỏ nhưng demo cần ô tìm và phân trang server để khớp thói quen vận hành và tránh gọi API liên tục khi gõ.

## 1.2 Bài toán
Mở rộng REST list (`q`, `page`, `size` → `PageResponse`) và FE `/network`: debounce 300ms khi gõ; đổi trang/perPage gọi ngay.

## 1.3 Cấp thiết
Không phân trang/search thì UI khó mở rộng khi danh mục tăng; debounce bảo vệ tải server.

## 1.4 Công nghệ
Spring Boot `PageResponse`; Next.js `useDebouncedValue` + Ant Design Table pagination.

Kết đoạn: Tầng API và UI cùng nhận tham số tìm/trang.
