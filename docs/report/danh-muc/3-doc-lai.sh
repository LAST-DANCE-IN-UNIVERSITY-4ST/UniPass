#!/bin/sh
# Đọc lại sau khi chạy thật (chỉ đọc, không ghi).
echo "Dòng trùng nhãn (đúng là 0):"; node scripts/gdocs.mjs captions | grep -c DUPLICATE
echo "Ảnh còn thiếu hoặc đã có:"; node scripts/gdocs.mjs insert-figures --map docs/report/figure-images.json | grep -E "ready|skip"
