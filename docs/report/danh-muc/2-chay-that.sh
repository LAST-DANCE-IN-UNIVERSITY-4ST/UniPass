#!/bin/sh
# Chạy thật, theo thứ tự. Dừng ngay khi có lệnh lỗi.
set -e
echo "== 1. xóa khối nhóm cũ còn sót ở 3.3.1"
node scripts/gdocs.mjs delete-block --from "Nhóm lớp: Giá vé và bán vé thời gian" --until "3.3.2." --first-after --yes || echo "(bỏ qua: khối này có thể đã xóa rồi)"
echo "== 2. xóa khối nhóm cũ còn sót ở 3.3.2"
node scripts/gdocs.mjs delete-block --from "Nhóm bảng: Lịch chạy đã công bố" --until "● Module Thu, Đo và phân bổ" --first-after --yes || echo "(bỏ qua: khối này có thể đã xóa rồi)"
echo "== 3. chèn ba khối module vào 3.3.1"
node scripts/gdocs.mjs insert-after-heading --heading "3.3.1. Biểu đồ thiết kế lớp thực thể" --file docs/report/doc-sections/3-3-1-lop-thuc-the-theo-module.md --yes
echo "== 4. đánh số lại hình và bảng"
node scripts/gdocs.mjs renumber-captions --out-dir docs/report/danh-muc --yes
echo "== 5. thay hai danh mục"
node scripts/gdocs.mjs replace-lists --tables docs/report/danh-muc/danh-muc-bang.txt --figures docs/report/danh-muc/danh-muc-hinh.txt --yes
echo "== 6. chèn ảnh"
node scripts/gdocs.mjs insert-figures --map docs/report/figure-images.json --replace "^Biểu đồ use case" --yes
echo "== xong"
