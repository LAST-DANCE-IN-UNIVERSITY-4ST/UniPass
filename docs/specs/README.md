# Specs

Mỗi phần dưới đây là một SRS theo dàn ý ISO/IEC/IEEE 29148:2018, viết tắt cho đồ án. Kiến trúc một trang theo arc42 rút gọn. Quyết định ghi theo ADR ngắn.

Đã xem trước khi viết, và không chép kho về repo:

| Nguồn | Vì sao chọn |
|---|---|
| [ISO/IEC/IEEE 29148:2018](https://www.iso.org/standard/72089.html) | Chuẩn quốc tế cho đặc tả yêu cầu phần mềm |
| [Dàn mục SRS công khai](https://github.com/bonellia/srs-ieee-latex) | Thấy thứ tự mục 1–5 |
| [arc42](https://arc42.org/overview), [kho mẫu](https://github.com/arc42/arc42-template) | Cách kể kiến trúc mà đội khác đọc được |
| [architecture-decision-record](https://github.com/architecture-decision-record/architecture-decision-record) | Cách ghi một quyết định: bối cảnh, lựa chọn, hệ quả |

Cột bảng vẫn ở [docs/database](../database/README.md). File spec không chép lại từng cột.

Việc từng task Jira vẫn nằm ở `.vibe/<mã>/`, không ghi đè lên đây.

## Cây thư mục

| Thư mục | Người | File |
|---|---|---|
| [template](template/srs.md) | Cả nhóm | Mẫu SRS và [mẫu ADR](template/adr.md) |
| [architecture](architecture/01-tong-quan.md) | Cả nhóm | Một trang kiến trúc, [công nghệ và demo](architecture/02-cong-nghe-va-demo.md), [ba ADR](architecture/adr/0001-pham-vi-p0.md) |
| [tuan-anh](tuan-anh/srs-01-dang-nhap.md) | Tuấn Anh | Đăng nhập, [tuyến](tuan-anh/srs-02-mang-luoi.md), [hành khách](tuan-anh/srs-03-hanh-khach.md) |
| [bao](bao/srs-04-gia.md) | Bảo | Giá, [ví](bao/srs-05-vi.md), [bán vé](bao/srs-06-ban-ve.md) |
| [kien](kien/srs-07-chuyen-di.md) | Kiên | Chuyến đi, [bù trừ](kien/srs-08-bu-tru.md), [gợi ý](kien/srs-10-ai.md) |
| [shared](shared/srs-09-khieu-nai.md) | Cả nhóm | Khiếu nại để giấy, [nền tảng](shared/srs-11-nen-tang.md) |

## Cách đọc một file

1. Mục 1 nói phần này để làm gì.
2. Bảng mục 3 là việc hệ thống phải làm. Mã không đổi khi sửa câu chữ.
3. Mục 4 là cách biết việc đó đúng.
4. Mục 5.1 còn trống là chưa được trả lời. Không code phần đó như thể đã chốt.

Trạng thái mọi SRS đang là `DRAFT`.
