# Overview — bản để dán vào đồ án

Mỗi chức năng, sau khi code xong, có ba file trong thư mục này. Mở file, chép nguyên mục vào chương tương ứng của báo cáo. Không chép từ `docs/database/` từng cột. Không chép từ `.vibe/`.

Mở đầu và kết luận không nằm ở đây. Hai phần đó vẫn là `docs/report/01-mo-dau.md` và `docs/report/06-ket-luan.md`.

## Chép vào đâu

| Trong đồ án | Lấy ở |
|---|---|
| Mở đầu | [docs/report/01-mo-dau.md](../report/01-mo-dau.md) |
| Chương 1. Cơ sở của chức năng | `chuong-1-co-so/<người>/` |
| Chương 2. Phân tích và thiết kế | `chuong-2-phan-tich-thiet-ke/<người>/` |
| Chương 3. Cài đặt và kiểm thử | `chuong-3-cai-dat-kiem-thu/<người>/` |
| Kết luận | [docs/report/06-ket-luan.md](../report/06-ket-luan.md) |

`<người>` là `bao`, `tuan-anh`, hoặc `kien`.

Dòng `Trạng thái dán: Sẵn sàng dán` nghĩa là các ca kiểm thử của chức năng đó đã chạy và khớp spec. Dòng `Chưa chạy test` hoặc `Chưa khớp spec` thì chưa đưa vào bản nộp.

Mục lục các chức năng đã viết: [00-muc-luc.md](00-muc-luc.md).

## Vì sao là ba chương này

Đồ án của hệ thống đã xây thì phần đầu là cơ sở và yêu cầu, phần giữa là thiết kế, phần sau là chương trình và kết quả chạy. Mỗi file mở bằng câu nói mục đó để làm gì và kết bằng một câu `Kết đoạn`. Bố cục nghiên cứu nhiều chương (tổng quan, phương pháp, phân tích dữ liệu) không dùng làm chỗ dán, vì bài này là hệ thống vé, không phải một bài thí nghiệm số liệu.

Hình dạng câu «phải» và bảng kiểm tra lấy theo cách SRS của nhóm, gốc là ISO/IEC/IEEE 29148:2018, xem [docs/specs/template/srs.md](../specs/template/srs.md).
