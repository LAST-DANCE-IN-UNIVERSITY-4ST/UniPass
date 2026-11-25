#!/bin/sh
# Chạy thử (chưa xóa gì): hai khối nhóm cũ còn sót.
node scripts/gdocs.mjs delete-block --from "Nhóm lớp: Giá vé và bán vé thời gian" --until "3.3.2." --first-after
node scripts/gdocs.mjs delete-block --from "Nhóm bảng: Lịch chạy đã công bố" --until "● Module Thu, Đo và phân bổ" --first-after
