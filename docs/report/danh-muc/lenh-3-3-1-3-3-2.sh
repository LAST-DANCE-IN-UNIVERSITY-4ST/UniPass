#!/bin/sh
# Mục 3.3.1 và 3.3.2: thay chín khối nhóm cũ bằng ba khối theo module (Tuấn Anh, Kiên, Bảo) và chèn ảnh.
# Chạy từ thư mục gốc repo, từng lệnh một. Mỗi lệnh chạy thử khi chưa có --yes; xem kết quả rồi thêm --yes.

# 1. Xóa 9 khối nhóm cũ ở 3.3.1 và 3.3.2 (18 lệnh dưới đây; khối cuối của mỗi mục dừng ở tiêu đề mục kế tiếp)
# --- mục 3.3.1
node scripts/gdocs.mjs delete-block --from "Nhóm lớp: Người dùng và phân quyền" --until "Nhóm lớp: Mạng lưới tuyến, điểm dừng và thiết bị"
node scripts/gdocs.mjs delete-block --from "Nhóm lớp: Mạng lưới tuyến, điểm dừng và thiết bị" --until "Nhóm lớp: Lịch chạy đã công bố"
node scripts/gdocs.mjs delete-block --from "Nhóm lớp: Lịch chạy đã công bố" --until "Nhóm lớp: Hành khách, căn cước và ưu đãi"
node scripts/gdocs.mjs delete-block --from "Nhóm lớp: Hành khách, căn cước và ưu đãi" --until "Nhóm lớp: Ví, thẻ và thanh toán"
node scripts/gdocs.mjs delete-block --from "Nhóm lớp: Ví, thẻ và thanh toán" --until "Nhóm lớp: Giá vé và bán vé thời gian"
node scripts/gdocs.mjs delete-block --from "Nhóm lớp: Giá vé và bán vé thời gian" --until "Nhóm lớp: Quẹt thẻ và chuyến đi"
node scripts/gdocs.mjs delete-block --from "Nhóm lớp: Quẹt thẻ và chuyến đi" --until "Nhóm lớp: Phân bổ doanh thu và bù trừ"
node scripts/gdocs.mjs delete-block --from "Nhóm lớp: Phân bổ doanh thu và bù trừ" --until "Nhóm lớp: Thông báo và nhật ký hệ thống"
node scripts/gdocs.mjs delete-block --from "Nhóm lớp: Thông báo và nhật ký hệ thống" --until "3.3.2."
# --- mục 3.3.2
node scripts/gdocs.mjs delete-block --from "Nhóm bảng: Người dùng và phân quyền" --until "Nhóm bảng: Mạng lưới tuyến, điểm dừng và thiết bị"
node scripts/gdocs.mjs delete-block --from "Nhóm bảng: Mạng lưới tuyến, điểm dừng và thiết bị" --until "Nhóm bảng: Lịch chạy đã công bố"
node scripts/gdocs.mjs delete-block --from "Nhóm bảng: Lịch chạy đã công bố" --until "Nhóm bảng: Hành khách, căn cước và ưu đãi"
node scripts/gdocs.mjs delete-block --from "Nhóm bảng: Hành khách, căn cước và ưu đãi" --until "Nhóm bảng: Ví, thẻ và thanh toán"
node scripts/gdocs.mjs delete-block --from "Nhóm bảng: Ví, thẻ và thanh toán" --until "Nhóm bảng: Giá vé và bán vé thời gian"
node scripts/gdocs.mjs delete-block --from "Nhóm bảng: Giá vé và bán vé thời gian" --until "Nhóm bảng: Quẹt thẻ và chuyến đi"
node scripts/gdocs.mjs delete-block --from "Nhóm bảng: Quẹt thẻ và chuyến đi" --until "Nhóm bảng: Phân bổ doanh thu và bù trừ"
node scripts/gdocs.mjs delete-block --from "Nhóm bảng: Phân bổ doanh thu và bù trừ" --until "Nhóm bảng: Thông báo và nhật ký hệ thống"
node scripts/gdocs.mjs delete-block --from "Nhóm bảng: Thông báo và nhật ký hệ thống" --until "3.3.3."

# 2. Sửa câu mở đầu của 3.3.2 (cũ ghi 61 bảng, chín nhóm)
node scripts/gdocs.mjs replace-text --from "Cơ sở dữ liệu của UniPass chạy trên PostgreSQL 16" --substring --to "Cơ sở dữ liệu của UniPass chạy trên PostgreSQL 16, mọi thay đổi cấu trúc là một tệp đánh số của Flyway. Có 66 bảng và 969 cột, chia theo ba module của nhóm, mỗi bảng nằm đúng một module. Mỗi biểu đồ vẽ đủ bảng, cột và khóa ngoại của một module. Khóa chính có biểu tượng chìa khóa, chữ N đánh dấu cột được để trống, chữ U đánh dấu cột duy nhất."

# 3. Chèn ba khối module vào cuối mỗi mục (tiêu đề, đoạn giới thiệu, chú thích hình; 3.3.2 có thêm danh sách bảng và cột)
node scripts/gdocs.mjs insert-after-heading --heading "3.3.1. Biểu đồ thiết kế lớp thực thể" --file docs/report/doc-sections/3-3-1-lop-thuc-the-theo-module.md
node scripts/gdocs.mjs insert-after-heading --heading "3.3.2. Biểu đồ thiết kế cơ sở dữ liệu" --file docs/report/doc-sections/3-3-2-co-so-du-lieu-theo-module.md

# 4. Đánh số lại, thay danh mục, chèn ảnh
node scripts/gdocs.mjs renumber-captions --out-dir docs/report/danh-muc
node scripts/gdocs.mjs replace-lists --tables docs/report/danh-muc/danh-muc-bang.txt --figures docs/report/danh-muc/danh-muc-hinh.txt
node scripts/gdocs.mjs insert-figures --map docs/report/figure-images.json --width 450
