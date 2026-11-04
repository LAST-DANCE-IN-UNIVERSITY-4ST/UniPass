# QUY TRÌNH NGHIỆP VỤ LẬP KỲ BÙ TRỪ, XÁC NHẬN SAO KÊ VÀ PHÊ DUYỆT HAI CẤP
## HỆ THỐNG UNIPASS - LIÊN THÔNG VẬN TẢI HÀNH KHÁCH CÔNG CỘNG (BUS - METRO)

> Phạm vi: từ lúc mở kỳ đến lúc kỳ được phê duyệt xong và khóa số. **Không bao gồm** chi trả, lệnh chuyển tiền, Kho bạc.
> Tài liệu này mô tả nghiệp vụ. Các quyết định ở mục 13.1 đã được đưa vào đặc tả và mã ở task UNI-73 (04/11/2026), trừ chữ ký số (tạm thời chưa làm). Chi tiết kỹ thuật xem [srs-08-bu-tru.md](../specs/kien/srs-08-bu-tru.md) và [08-revenue-clearing.md](../database/08-revenue-clearing.md).

---

## MỤC LỤC
1. [Mục đích và phạm vi](#1-mục-đích-và-phạm-vi)
2. [Căn cứ pháp lý, chuẩn mực kỹ thuật và bảy trụ cột](#2-căn-cứ-pháp-lý-chuẩn-mực-kỹ-thuật-và-bảy-trụ-cột)
3. [Nguyên tắc nghiệp vụ](#3-nguyên-tắc-nghiệp-vụ)
4. [Các bên tham gia](#4-các-bên-tham-gia)
5. [Tổng quan quy trình](#5-tổng-quan-quy-trình)
6. [Trạng thái của kỳ và của sao kê](#6-trạng-thái-của-kỳ-và-của-sao-kê)
7. [Quy trình chi tiết 7 bước](#7-quy-trình-chi-tiết-7-bước)
8. [Thông tin và hành động theo vai trò](#8-thông-tin-và-hành-động-theo-vai-trò)
9. [Quy định tính lại và quản lý phiên bản](#9-quy-định-tính-lại-và-quản-lý-phiên-bản)
10. [Ma trận từ chối](#10-ma-trận-từ-chối)
11. [Kiểm soát kép](#11-kiểm-soát-kép)
12. [Ví dụ minh họa](#12-ví-dụ-minh-họa)
13. [Quyết định đã chốt và nội dung còn lại](#13-quyết-định-đã-chốt-và-nội-dung-còn-lại)

---

## 1. MỤC ĐÍCH VÀ PHẠM VI

Hành khách trả tiền vé cho hệ thống, nhưng chuyến đi diễn ra trên nhiều tuyến của nhiều nhà vận hành (Transerco, Hanoi Metro). Cuối mỗi tháng cần trả lời ba câu hỏi:

1. **Mỗi nhà vận hành được hưởng bao nhiêu doanh thu?** Trả lời bằng *sao kê*.
2. **Nhà vận hành có đồng ý với con số đó không?** Trả lời bằng *xác nhận hoặc từ chối sao kê*.
3. **Cơ quan quản lý có chấp thuận kết quả không?** Trả lời bằng *phê duyệt hai cấp*.

Quy trình gồm: mở kỳ, tính kỳ, nhà vận hành xác nhận, xử lý khiếu nại, trình duyệt, duyệt cấp 1, duyệt cấp 2. Kỳ phê duyệt xong thì số liệu bị khóa.

Đối tượng của kỳ trong giai đoạn này:
- Chỉ kỳ theo **tháng**. Được mở kỳ cho tháng hiện tại để chạy thử.
- Doanh thu **vé lượt** ghi thẳng cho tuyến đã đi. Doanh thu **vé thời gian** (vé ngày, tuần, tháng) chia theo công thức DTi.
- Chưa tính doanh thu thẻ miễn phí, tiền mặt thu hộ, khấu trừ. Các khoản này bằng 0 và để ở dạng thiết kế.

## 2. CĂN CỨ PHÁP LÝ, CHUẨN MỰC KỸ THUẬT VÀ BẢY TRỤ CỘT

### 2.1. Cơ sở pháp lý và chuẩn mực kỹ thuật

Quy trình và kiến trúc hệ thống được xây dựng căn cứ trên hệ thống văn bản quy phạm pháp luật và tiêu chuẩn kỹ thuật hiện hành:

1. **Quyết định số 3316/QĐ-UBND của UBND TP. Hà Nội:** Ban hành Phương án vé liên thông đa phương thức cho hệ thống vận tải hành khách công cộng có trợ giá trên địa bàn TP. Hà Nội (quy định rõ cơ cấu vé đơn, vé đa phương thức và công thức phân bổ doanh thu theo tỷ trọng chuyến đi).
2. **Quyết định số 3680/QĐ-UBND của UBND TP. Hà Nội:** Ban hành Quy định về quản lý và hướng dẫn áp dụng các tiêu chuẩn kỹ thuật cho hệ thống thu soát vé tự động (AFC) liên thông dùng trong giao thông công cộng trên địa bàn TP. Hà Nội (giao Sở Giao thông Vận tải chịu trách nhiệm quản lý nhà nước toàn diện hệ thống AFC liên thông; Trung tâm Quản lý & Điều hành Giao thông công cộng vận hành FMC Cấp 5).
3. **Luật Giao dịch điện tử số 20/2023/QH15:** Ràng buộc giá trị pháp lý của chữ ký số, thông điệp dữ liệu tài chính và chứng từ điện tử.
4. **Luật Kế toán số 88/2015/QH13 và Luật Ngân sách Nhà nước:** Nguyên tắc đối soát, lưu vết chứng từ chi trả kinh phí trợ giá và kiểm toán nhà nước.
5. **Tiêu chuẩn kỹ thuật quốc tế và quốc gia:**
   * **ISO/IEC 24014-1:** Public Transport - Interoperable Fare Management System (kiến trúc chuẩn hệ thống quản lý vé liên thông đa nhà khai thác).
   * **TCVN ISO/IEC 27001 / 27002:** An toàn an ninh thông tin và quản lý vận hành.
   * **TCVN 11930:2017:** Yêu cầu bảo đảm an toàn hệ thống thông tin theo cấp độ (cấp độ 3 bắt buộc đối với hệ thống bù trừ trung tâm FMC).

Các căn cứ được dùng trong quy trình này như sau:

| Căn cứ | Dùng trong quy trình |
|---|---|
| Quyết định 3316, Phụ lục I mục 3.4 | Công thức chia doanh thu vé thời gian theo số lượt lên và cự ly trên từng tuyến (bước 2) |
| Quyết định 3680, Điều 19.1 | Trung tâm Quản lý và Điều hành vận hành trung tâm thanh toán bù trừ: bên lập kỳ và duyệt cấp 1 |
| Quyết định 3680, Điều 15.4 | Doanh thu phân chia theo từng tuyến, từng đơn vị vận hành: nội dung của sao kê |
| Quyết định 3680, Điều 2.2 | Báo cáo cho đơn vị vận hành: sao kê gửi từng nhà vận hành |
| Quyết định 3680, phần giao Sở Giao thông Vận tải quản lý nhà nước hệ thống AFC liên thông | Căn cứ để Sở Giao thông Vận tải là cơ quan duyệt cấp 2 (quản lý chuyên ngành) |
| Luật Giao dịch điện tử; Luật Kế toán; Luật Ngân sách Nhà nước | Giá trị pháp lý của lượt duyệt, lưu vết chứng từ, kiểm toán (trụ cột 6) |
| ISO/IEC 24014-1 | Định hướng thiết kế liên thông nhiều nhà khai thác (trụ cột 7) |
| TCVN ISO/IEC 27001/27002, TCVN 11930:2017 | Định hướng an toàn thông tin của hệ thống bù trừ (trụ cột 2) |

Ghi chú về mức độ áp dụng: văn bản gốc Quyết định 3680 do dự án đã đọc ghi tại [can-cu-qd-3680.md](../database/can-cu-qd-3680.md) không quy định mốc chốt sổ hay thứ tự các cấp duyệt. Hai cấp duyệt trong tài liệu này là quy trình nghiệp vụ của dự án. Các luật và tiêu chuẩn từ mục 3 đến mục 5 là căn cứ định hướng; dự án **chưa đánh giá đạt** từng tiêu chuẩn (xem cột "Tình trạng" ở mục 2.2).

### 2.2. Bảy trụ cột và cách quy trình bảo đảm

```
        ┌────────────────────────────────────────────────────────┐
        │        HỆ THỐNG BÙ TRỪ VÀ PHÂN BỔ DOANH THU LIÊN THÔNG │
        └───────────────────────────┬────────────────────────────┘
         3 TRỤ CỘT CƠ BẢN           │      4 TIÊU CHÍ CỐT LÕI MỞ RỘNG
  ┌──────────────────────────────┐  │  ┌────────────────────────────────────┐
  │ 1. MINH BẠCH (Transparency)  │  │  │ 4. HIỆU QUẢ & VẬN HÀNH (SLA, Auto) │
  │ 2. AN TOÀN (Security & PKI)  │  │  │ 5. DÒNG TIỀN (Carve-out, T+1)      │
  │ 3. QUYỀN LỢI CÁC BÊN (Tenant)│  │  │ 6. PHÁP LÝ & KIỂM TOÁN (Compliance) │
  └──────────────────────────────┘  │  │ 7. KHẢ NĂNG MỞ RỘNG (Scalability)  │
                                    │  └────────────────────────────────────┘
```

Tình trạng: **Có** = đã xây dựng ở giai đoạn này; **Một phần** = có một phần; **Đã chốt, chưa xây dựng** = người phụ trách đã chốt đưa vào quy trình, chưa có trong thiết kế và mã; **Thiết kế** = đã nêu trong thiết kế hoặc tài liệu, chưa xây dựng; **Không làm** = đã chốt không áp dụng; **Tạm thời chưa làm** = đã chốt hoãn.

| # | Trụ cột | Yêu cầu | Quy trình bảo đảm bằng | Tình trạng |
|---|---|---|---|---|
| 1 | **Minh bạch** | Bất biến dữ liệu (ghi một lần, chỉ đọc) | Phiên bản cũ giữ nguyên, không sửa, không xóa. Từ lúc chờ duyệt không thêm hoặc bớt sao kê và dòng chi tiết. Lượt duyệt chỉ thêm. Sau khi duyệt, số không sửa (nguyên tắc 5, 9; mục 9, 11) | Có |
| | | Truy nguyên công thức | Mỗi dòng chia ghi số lượt lên, cự ly, đơn giá áp dụng, trọng số và phiên bản công thức | Có |
| | | Biến động giữa các phiên bản (Delta Diff) | Người lập kỳ và người duyệt xem so sánh hai phiên bản trên một màn hình: đơn vị nào đổi số, tuyến nào đổi, đổi bao nhiêu | Đã chốt, chưa xây dựng (§13 mục 5) |
| 2 | **An toàn** | Tách biệt dữ liệu giữa các đơn vị | Kế toán nhà vận hành chỉ thấy sao kê và tệp của đơn vị mình (mục 4, 11) | Có |
| | | Xác thực đa nhân tố | Nhân viên nhập mã OTP mỗi lần đăng nhập. Xác thực riêng cho thao tác duyệt: tạm thời bỏ trong phạm vi đồ án | Một phần (OTP khi đăng nhập có; xác thực riêng cho thao tác duyệt tạm thời bỏ) |
| | | Mã hóa đầu cuối, ký số HSM/Cloud PKI | Tệp bằng chứng có mã băm SHA-256 chống sửa. Chưa có chữ ký số của người duyệt | Tạm thời chưa làm (§13 mục 8) |
| 3 | **Quyền lợi các bên** | Khiếu nại độc lập | Nhà vận hành từ chối sao kê kèm lý do và tệp bằng chứng. Không ai thay mặt đơn vị xác nhận; chỉ khi đơn vị im lặng quá thời hạn xác nhận (5 ngày) thì hệ thống tự xác nhận và ghi rõ là tự xác nhận (bước 3) | Có (tự xác nhận: đã chốt, chưa xây dựng) |
| | | Bảo vệ bí mật kinh doanh giữa các nhà vận hành | Mỗi đơn vị chỉ xem số liệu của mình. Người duyệt xem toàn kỳ | Có |
| | | Giải quyết tranh chấp chính thức (hồ sơ, trọng tài) | Chưa có. Hiện người lập kỳ xử lý và tính lại | Thiết kế |
| 4 | **Hiệu quả và vận hành** | SLA điện tử, cảnh báo tự động | Sao kê quá thời hạn xác nhận (5 ngày) không phản hồi thì tự xác nhận. Hiển thị đồng hồ đếm ngược. Danh sách việc chờ theo vai trò, không gửi thư hay tin nhắn (§13 mục 1, 6) | Đã chốt, chưa xây dựng |
| | | Đối soát theo ngoại lệ | Hệ thống chặn đúng điểm có vấn đề: còn sao kê chưa xác nhận, dữ liệu đầu vào đã đổi, người duyệt sai vai trò. Lọc giao dịch lỗi, quẹt trùng thuộc phân hệ đo đếm | Một phần |
| 5 | **Dòng tiền** | Tách khoản tranh chấp (carve-out) | Không áp dụng. Một sao kê bị từ chối thì cả kỳ chờ đến khi tính lại (§13 mục 2) | Không làm |
| | | Dung sai tự xử lý chênh lệch nhỏ (0,05%) | Chưa có. Hiện số tiền là số nguyên đồng, phần dư khi chia cộng cho tuyến có phần lẻ lớn nhất | Thiết kế |
| | | Kết chuyển giao dịch trễ hạn sang kỳ T+1 | Chưa có. Hiện sai sót sau duyệt xử lý bằng kỳ điều chỉnh (chưa xây dựng) | Thiết kế |
| 6 | **Pháp lý và kiểm toán** | Lưu vết người duyệt có thời điểm | Mỗi lượt duyệt ghi người, thời điểm, phiên bản, cấp, lý do. Mọi thao tác ghi nhật ký hệ thống | Có |
| | | Biên bản đối soát và phê duyệt ký số PKI có dấu thời gian; biểu mẫu chuẩn Kho bạc | Chưa có chữ ký số, chưa xuất biên bản, chưa có biểu mẫu Kho bạc | Thiết kế |
| 7 | **Mở rộng và tương thích** | Thêm tuyến, thêm nhà vận hành, thêm loại phương tiện | Mỗi tổ chức bù trừ tự có một sao kê. Người phải duyệt đọc từ bảng cấu hình, không viết cứng | Một phần |
| | | API chuẩn hóa theo ISO/IEC 24014-1; tích hợp metro tuyến 2, 3, xe buýt điện, xe đạp công cộng, CCCD | Chưa đối chiếu với tiêu chuẩn | Thiết kế |

Tiêu chí "tạm ứng một phần cho phần không tranh chấp" **không** thuộc phạm vi tài liệu này (theo yêu cầu loại bỏ, quy trình không có bước chi trả).

## 3. NGUYÊN TẮC NGHIỆP VỤ

| # | Nguyên tắc | Ý nghĩa |
|---|---|---|
| 1 | **Số tiền là số nguyên đồng** | Không có số lẻ. Phần dư khi chia được cộng cho tuyến có phần lẻ lớn nhất, nên tổng các tuyến luôn đúng bằng giá vé |
| 2 | **Một công thức, một nơi tính** | Màn hình chỉ hiển thị, không tự tính tiền. Trí tuệ nhân tạo không được ghi số tiền |
| 3 | **Người lập kỳ không được duyệt kỳ của mình** | Người lập và mọi người duyệt trong cùng một phiên bản phải là những người khác nhau |
| 4 | **Nhà vận hành xác nhận trước khi trình duyệt** | Kỳ chỉ được trình khi mọi nhà vận hành đã xác nhận sao kê, hoặc sao kê đã được hệ thống tự xác nhận do quá thời hạn xác nhận (5 ngày) không phản hồi |
| 5 | **Mỗi lần tính lại là một phiên bản mới** | Phiên bản cũ giữ nguyên, không sửa, không xóa, để kiểm toán |
| 6 | **Lượt duyệt chỉ có giá trị trong đúng phiên bản** | Tính lại thì phải duyệt lại từ cấp 1 |
| 7 | **Dữ liệu đầu vào đổi thì dừng** | Hệ thống kiểm dữ liệu đầu vào nguyên vẹn lúc trình và trước mỗi lượt duyệt |
| 8 | **Từ chối phải có lý do và bắt buộc đính kèm tệp; xác nhận, duyệt có thể đính kèm tệp** | Áp dụng cho cả nhà vận hành và người duyệt ở mọi cấp. Từ chối: tối thiểu 1 tệp. Xác nhận hoặc duyệt: tệp tùy chọn. Loại tệp: PDF, DOCX, XLSX, CSV, PNG, JPG. Tệp là căn cứ để người lập kỳ biết sai ở đâu và để kiểm toán. Ngoại lệ: kỳ do hệ thống tự từ chối vì dữ liệu đầu vào đã đổi, không có người đính kèm |
| 9 | **Sau khi duyệt xong, số không sửa** | Sai sót phát hiện sau đó xử lý bằng một kỳ điều chỉnh riêng (đã thiết kế, chưa xây dựng) |
| 10 | **Mỗi thao tác đều có dấu vết** | Ai, lúc nào, kỳ nào, phiên bản nào |

## 4. CÁC BÊN THAM GIA

| Bên | Đơn vị | Vai trò trong quy trình | Được xem |
|---|---|---|---|
| **Người lập kỳ** | Trung tâm Quản lý và Điều hành (FMC) | Mở kỳ, tính kỳ, xử lý khiếu nại, tính lại, trình duyệt | Toàn bộ kỳ và sao kê |
| **Kế toán nhà vận hành** | Transerco, Hanoi Metro | Xác nhận hoặc từ chối sao kê của **đơn vị mình**, bắt buộc đính kèm tệp khi từ chối | Chỉ sao kê của đơn vị mình |
| **Người duyệt cấp 1** | Trung tâm Quản lý và Điều hành | Thẩm định tổng thể, duyệt hoặc từ chối | Toàn bộ kỳ, sao kê, lịch sử duyệt |
| **Người duyệt cấp 2 - quản lý chuyên ngành** | Sở Giao thông Vận tải | Duyệt hoặc từ chối | Như trên |
| **Người duyệt cấp 2 - tài chính** | Sở Tài chính | Cùng duyệt cấp 2, **chỉ khi kỳ có trợ giá** | Như trên |
| **Bên quan sát** | Kiểm toán, hỗ trợ, cán bộ xem của Sở Tài chính | Chỉ xem, không duyệt được | Theo phân quyền |

Quy tắc nhóm đơn vị: Sở Giao thông Vận tải và Sở Tài chính duyệt **độc lập**, ai duyệt trước cũng được.

## 5. TỔNG QUAN QUY TRÌNH

### 5.1. Luồng tổng quát theo từng bên

```mermaid
flowchart TD
    subgraph LAP["NGƯỜI LẬP KỲ (Trung tâm QL&ĐH)"]
        B1["Bước 1. Mở kỳ tháng<br/>Kỳ: DRAFT"]
        B2["Bước 2. Tính kỳ<br/>Sinh sao kê cho từng nhà vận hành<br/>Kỳ: CALCULATED"]
        B4["Bước 4. Xử lý khiếu nại<br/>Sửa nguồn, TÍNH LẠI<br/>Phiên bản + 1"]
        B5["Bước 5. Trình duyệt<br/>Kỳ: PENDING_APPROVAL"]
    end

    subgraph NVH["NHÀ VẬN HÀNH (Transerco, Metro)"]
        B3{"Bước 3. Xem sao kê<br/>của đơn vị mình"}
        OK["Xác nhận<br/>Sao kê: CONFIRMED"]
        NO["Từ chối + lý do + tệp bắt buộc<br/>Sao kê: DISPUTED"]
        AUTO["Quá thời hạn 5 ngày<br/>không phản hồi<br/>Hệ thống tự xác nhận<br/>Sao kê: AUTO_CONFIRMED"]
    end

    subgraph DUYET["NGƯỜI DUYỆT"]
        B6["Bước 6. Duyệt cấp 1<br/>Trung tâm QL&ĐH<br/>Kỳ: LEVEL_1_APPROVED"]
        B7["Bước 7. Duyệt cấp 2<br/>Sở GTVT<br/>+ Sở Tài chính nếu có trợ giá"]
        END_OK(["KỲ APPROVED<br/>Khóa số, sao kê FINAL"])
        RJ["Kỳ bị từ chối<br/>Kỳ: REJECTED"]
    end

    B1 --> B2 --> B3
    B3 -->|Đồng ý| OK
    B3 -->|Không đồng ý| NO
    B3 -->|Không phản hồi| AUTO
    NO --> B4
    B4 -->|Phiên bản mới, xác nhận lại| B3
    OK -->|Mọi sao kê đã xác nhận<br/>và dữ liệu đầu vào không đổi| B5
    AUTO -->|Tính như đã xác nhận| B5
    B5 --> B6
    B6 -->|Duyệt| B7
    B7 -->|Đủ lượt duyệt| END_OK
    B6 -->|Từ chối + lý do<br/>hoặc dữ liệu đầu vào đã đổi| RJ
    B7 -->|Từ chối + lý do<br/>hoặc dữ liệu đầu vào đã đổi| RJ
    RJ -->|Người lập tính lại<br/>Phiên bản + 1| B4

    classDef start fill:#e8f5e9,stroke:#2e7d32,color:#1b5e20
    classDef wait fill:#fff8e1,stroke:#f9a825,color:#6d4c00
    classDef bad fill:#ffebee,stroke:#c62828,color:#7f0000
    classDef done fill:#e3f2fd,stroke:#1565c0,color:#0d47a1
    class B1,B2 start
    class B3,B5,B6,B7,OK,AUTO wait
    class NO,RJ,B4 bad
    class END_OK done
```

Cách đọc: mỗi khung là một bên. Màu xanh lá là bước khởi tạo, vàng là bước chờ hoặc kiểm tra, đỏ là nhánh bị từ chối phải làm lại, xanh dương là kết thúc.

### 5.2. Diễn tiến theo thời gian (một vòng không có khiếu nại)

```mermaid
sequenceDiagram
    autonumber
    actor L as Người lập kỳ
    actor N as Kế toán nhà vận hành
    actor C1 as Cấp 1: Trung tâm
    actor C2 as Cấp 2: Sở GTVT (+ Sở Tài chính)
    participant H as Hệ thống

    L->>H: Mở kỳ tháng
    L->>H: Tính kỳ
    H-->>N: Sao kê phiên bản 1 của đơn vị mình
    N->>H: Xác nhận
    L->>H: Trình duyệt
    H->>H: Kiểm mọi sao kê đã xác nhận, dữ liệu đầu vào không đổi
    C1->>H: Duyệt cấp 1
    H->>H: Kiểm khác người lập, đúng vai trò, dữ liệu không đổi
    C2->>H: Duyệt cấp 2
    H-->>L: Kỳ APPROVED, khóa số
```

### 5.3. Ba nhánh làm lại

```mermaid
flowchart LR
    A["Sao kê bị nhà vận hành<br/>từ chối"] --> D
    B["Người duyệt<br/>từ chối kỳ"] --> D
    C["Hệ thống phát hiện<br/>dữ liệu đầu vào đã đổi"] --> D
    D["Người lập TÍNH LẠI"] --> E["Phiên bản + 1<br/>Sao kê cũ: SUPERSEDED"]
    E --> F["Mọi nhà vận hành<br/>xác nhận lại"]
    F --> G["Trình duyệt<br/>Duyệt lại từ cấp 1"]
```

## 6. TRẠNG THÁI CỦA KỲ VÀ CỦA SAO KÊ

### 6.1. Trạng thái của kỳ

```
DRAFT ─► CALCULATED ─► PENDING_APPROVAL ─► LEVEL_1_APPROVED ─► APPROVED
              │ ▲               │                  │
              │ │               └────────┬─────────┘
              │ └── DRAFT ◄── REJECTED ◄─┘   (bị từ chối: tính lại, phiên bản + 1)
              └─ có sao kê bị từ chối: đứng yên ở CALCULATED, chờ tính lại
```

| Trạng thái | Tên nghiệp vụ | Ý nghĩa | Chuyển tiếp khi |
|---|---|---|---|
| `DRAFT` | Khởi tạo | Kỳ vừa mở, hoặc vừa được tính lại, chưa có kết quả | Tính xong |
| `CALCULATED` | Đã tính | Có sao kê của từng nhà vận hành, đang chờ xác nhận | Mọi sao kê đã xác nhận hoặc tự xác nhận thì được trình duyệt |
| `PENDING_APPROVAL` | Chờ cấp 1 duyệt | Đã trình, khóa số liệu | Đủ lượt duyệt cấp 1 |
| `LEVEL_1_APPROVED` | Cấp 1 đã duyệt | Chờ cấp 2 | Đủ lượt duyệt cấp 2 |
| `APPROVED` | Đã phê duyệt | Số liệu khóa vĩnh viễn | Kết thúc phạm vi tài liệu |
| `REJECTED` | Bị từ chối | Người duyệt từ chối, hoặc hệ thống phát hiện dữ liệu đầu vào đã đổi | Người lập tính lại |

Dự án không dùng trạng thái `FINALIZED`: `APPROVED` đã là khóa số.

### 6.2. Trạng thái của sao kê

| Trạng thái | Tên nghiệp vụ | Ý nghĩa |
|---|---|---|
| `DRAFT` | Chờ xác nhận | Sao kê mới sinh, đơn vị chưa trả lời |
| `CONFIRMED` | Đã xác nhận | Kế toán nhà vận hành đồng ý với số liệu |
| `AUTO_CONFIRMED` | Tự xác nhận | Quá thời hạn xác nhận (5 ngày) đơn vị không xác nhận cũng không từ chối. Có giá trị như đã xác nhận để trình duyệt, nhưng ghi rõ do hệ thống tự xác nhận |
| `DISPUTED` | Bị từ chối | Kế toán không đồng ý, đã ghi lý do và tệp |
| `SUPERSEDED` | Mất hiệu lực | Phiên bản cũ, do kỳ đã được tính lại. Vẫn giữ nguyên số liệu, lý do, tệp |
| `FINAL` | Chốt | Kỳ đã phê duyệt, sao kê đã xác nhận hoặc tự xác nhận được chốt |

## 7. QUY TRÌNH CHI TIẾT 7 BƯỚC

### BƯỚC 1: Mở kỳ
* **Người thực hiện:** Người lập kỳ.
* **Điều kiện:** Tháng đó chưa có kỳ thường nào còn hiệu lực. Mỗi tháng chỉ có một kỳ.
* **Việc làm:** Chọn tháng, mở kỳ. Hệ thống đặt mã kỳ dạng `CLR-20261001-001` (ngày bắt đầu kỳ, số thứ tự 3 chữ số).
* **Kết quả:** Kỳ ở trạng thái `DRAFT`, phiên bản 1.

### BƯỚC 2: Tính kỳ
* **Người thực hiện:** Người lập kỳ.
* **Hệ thống làm:**
  1. Lấy các phân bổ vé thời gian có cửa sổ kết thúc trong kỳ và chưa thuộc kỳ nào. Mỗi phân bổ chia sẵn tiền theo từng tuyến.
  2. Lấy doanh thu vé lượt, mỗi dòng ứng với một (đơn vị, tuyến, ngày vận hành).
  3. Gom thành **một sao kê cho mỗi nhà vận hành**, kể cả khi mọi số bằng 0.
  4. Ghi lại "dấu vân tay" của dữ liệu đầu vào để sau này phát hiện sửa đổi.
* **Kết quả:** Kỳ `CALCULATED`. Mỗi nhà vận hành có sao kê `DRAFT`, mã dạng `CLR-20261001-001-TRANSERCO-V1`.
* **Kiểm soát:** Tổng tiền các dòng chia cho vé thời gian của một đơn vị bằng đúng tổng phân bổ kỳ đã nhận.

### BƯỚC 3: Nhà vận hành xác nhận hoặc từ chối sao kê
* **Người thực hiện:** Kế toán nhà vận hành, chỉ với sao kê của đơn vị mình.
* **Xem được:** Tổng doanh thu; theo từng tuyến và phương thức: số lượt lên xe, tổng cự ly (km), số tiền; các phiên bản cũ kèm lý do và tệp.
* **Hành vi:**
  * **Đồng ý:** bấm xác nhận, có thể đính kèm tệp (ví dụ biên bản đối soát nội bộ). Sao kê thành `CONFIRMED`.
  * **Không đồng ý:** nhập lý do (bắt buộc) và đính kèm **ít nhất 1 tệp** bằng chứng (bắt buộc), rồi từ chối. Thiếu lý do hoặc thiếu tệp thì không từ chối được. Sao kê thành `DISPUTED`.
* **Quy định tệp đính kèm** (chung cho mọi lần xác nhận, duyệt, từ chối, xem mục 10): PDF, DOCX, XLSX, CSV, PNG, JPG; tối đa 5 MB mỗi tệp; tối đa 5 tệp mỗi lần; tải lên trước khi gửi quyết định. Sau khi gửi, không xóa, không thay. Hệ thống lưu mã băm của từng tệp để chống sửa.
* **Quá hạn không phản hồi:** nếu quá **thời hạn xác nhận 5 ngày** kể từ lúc sao kê được sinh (kỳ chuyển `CALCULATED`) mà đơn vị không xác nhận cũng không từ chối, hệ thống tự xác nhận (`AUTO_CONFIRMED`) để kỳ không bị treo. Sao kê hiển thị đồng hồ đếm ngược thời gian còn lại. Tự xác nhận có giá trị như xác nhận để trình duyệt, và được ghi rõ là hệ thống tự xác nhận, không phải do kế toán bấm. Hạn 5 ngày tính liên tục theo lịch; trong phạm vi đồ án chưa xử lý ngày nghỉ, ngày lễ (§13.2). Sau khi sao kê đã tự xác nhận, đơn vị **không** còn từ chối được sao kê đó; muốn sửa phải do người duyệt từ chối kỳ rồi tính lại.
* **Danh sách việc chờ:** mỗi người dùng thấy danh sách sao kê hoặc kỳ đang chờ mình xử lý. Hệ thống không gửi thư hay tin nhắn.

### BƯỚC 4: Xử lý kết quả xác nhận
Người lập kỳ theo dõi tiến độ từng đơn vị.

| Tình huống | Trạng thái kỳ | Người lập kỳ làm |
|---|---|---|
| Còn đơn vị chưa trả lời, chưa hết thời hạn xác nhận | `CALCULATED` | Chờ. Chưa được trình duyệt. Xem đồng hồ đếm ngược của từng đơn vị |
| Đơn vị quá thời hạn xác nhận không trả lời | `CALCULATED` | Sao kê tự xác nhận (`AUTO_CONFIRMED`). Tính như đã xác nhận |
| Có đơn vị từ chối | `CALCULATED` (đứng yên) | Đọc lý do và tệp. Sửa nguồn nếu số sai. **Tính lại** để có phiên bản mới |
| Mọi đơn vị đã xác nhận hoặc tự xác nhận | `CALCULATED` | Sang bước 5 |

Khi tính lại: phiên bản tăng 1; **toàn bộ** sao kê phiên bản cũ thành `SUPERSEDED`, kể cả sao kê đã xác nhận; mọi đơn vị xác nhận lại bộ sao kê mới. Phần xử lý tranh chấp chính thức (hồ sơ, trọng tài) chưa xây dựng. Hiện nhà vận hành chỉ ghi lý do và đính kèm bằng chứng.

### BƯỚC 5: Trình duyệt
* **Người thực hiện:** Chính người lập kỳ.
* **Điều kiện:** Mọi sao kê của phiên bản hiện tại đã xác nhận hoặc tự xác nhận, dữ liệu đầu vào chưa bị thay đổi so với lúc tính.
* **Kết quả:** Kỳ `PENDING_APPROVAL`. Từ lúc này số liệu bị khóa, không thêm hay bớt sao kê.
* **Nếu dữ liệu đầu vào đã đổi:** không trình được, kỳ ở lại `CALCULATED`, phải tính lại.

### BƯỚC 6: Duyệt cấp 1 (Trung tâm Quản lý và Điều hành)
* **Người thực hiện:** Người duyệt cấp 1.
* **Hệ thống kiểm trước khi ghi nhận:**
  1. Người duyệt không phải người lập kỳ.
  2. Kỳ đang chờ duyệt.
  3. Dữ liệu đầu vào còn nguyên vẹn.
  4. Người duyệt chưa duyệt lượt nào trong phiên bản này.
  5. Đúng vai trò và đúng loại đơn vị theo cấu hình duyệt.
* **Hành vi:**
  * **Duyệt:** kỳ thành `LEVEL_1_APPROVED`. Có thể đính kèm tệp (ví dụ biên bản thẩm định).
  * **Từ chối:** bắt buộc lý do (tối đa 500 ký tự) và **ít nhất 1 tệp** (công văn, phiếu yêu cầu chỉnh sửa, bảng đối chiếu...). Thiếu lý do hoặc thiếu tệp thì không từ chối được. Kỳ thành `REJECTED`.

### BƯỚC 7: Duyệt cấp 2 (cơ quan quản lý nhà nước)
* **Người thực hiện:** Sở Giao thông Vận tải. Thêm Sở Tài chính nếu kỳ có trợ giá.
* **Luật:**
  * Kỳ **không có trợ giá**: Sở Giao thông Vận tải duyệt là xong.
  * Kỳ **có trợ giá**: cả hai Sở phải duyệt, thứ tự nào cũng được. Mới một Sở duyệt thì kỳ vẫn chờ.
  * Cùng 5 kiểm tra như bước 6.
* **Kết quả duyệt đủ:** kỳ `APPROVED`, sao kê đã xác nhận thành `FINAL`, số liệu khóa vĩnh viễn. Mỗi Sở có thể đính kèm tệp khi duyệt (ví dụ biên bản nghiệm thu).
* **Kết quả từ chối:** bắt buộc lý do và **ít nhất 1 tệp** (như công văn của Sở). Kỳ `REJECTED`. Phải tính lại phiên bản mới và duyệt lại từ cấp 1.

Ghi chú: giai đoạn này chưa tính trợ giá, nên chạy thử đi theo nhánh một Sở. Nhánh hai Sở đã xây dựng và đã có kiểm thử riêng.

## 8. THÔNG TIN VÀ HÀNH ĐỘNG THEO VAI TRÒ

### 8.1. Kế toán nhà vận hành
**Thông tin hiển thị**
* Tổng doanh thu của đơn vị trong kỳ.
* Bảng theo từng tuyến và phương thức: số lượt lên xe, cự ly (km), số tiền.
* Số phiên bản hiện tại, trạng thái sao kê.
* Đồng hồ đếm ngược thời gian còn lại để xác nhận hoặc từ chối (tính theo thời hạn 5 ngày).
* Danh sách việc chờ: các sao kê của đơn vị đang chờ mình trả lời.
* Các phiên bản cũ của đơn vị mình: số liệu, người xác nhận hoặc từ chối, thời điểm, lý do, tệp.
* Màn hình so sánh phiên bản hiện tại với phiên bản trước của đơn vị mình.

**Hành động**
| Hành động | Điều kiện | Kết quả |
|---|---|---|
| Xác nhận | Sao kê chờ xác nhận, đúng đơn vị; tệp tùy chọn | `CONFIRMED` |
| Từ chối | Có lý do và ít nhất 1 tệp | `DISPUTED` |
| Không làm gì trong thời hạn xác nhận | Hệ thống tự thực hiện | `AUTO_CONFIRMED` |
| Tải tệp đính kèm | Trước khi gửi quyết định, đúng loại và dung lượng | Tệp gắn với sao kê |

### 8.2. Người lập kỳ
**Thông tin hiển thị**
* Trạng thái kỳ, phiên bản, mã kỳ.
* Bảng tiến độ: mỗi đơn vị một dòng (chờ xác nhận, đã xác nhận, tự xác nhận, bị từ chối) kèm lý do, tệp và đồng hồ đếm ngược.
* Tổng doanh thu toàn kỳ.
* Lịch sử duyệt theo phiên bản.
* Màn hình so sánh hai phiên bản của kỳ.
* Danh sách việc chờ: kỳ cần tính lại, kỳ sẵn sàng trình duyệt.

**Hành động**
| Hành động | Điều kiện |
|---|---|
| Mở kỳ | Tháng chưa có kỳ |
| Tính kỳ | Kỳ mới mở |
| Tính lại | Kỳ bị từ chối, hoặc kỳ `CALCULATED` có sao kê bị từ chối. **Không được** khi đang chờ duyệt hoặc đã duyệt |
| Trình duyệt | Mọi sao kê đã xác nhận hoặc tự xác nhận, dữ liệu đầu vào nguyên vẹn |

### 8.3. Người duyệt cấp 1 và cấp 2
**Thông tin hiển thị**
* Kỳ, phiên bản, sao kê từng đơn vị, tổng tiền.
* Lịch sử khiếu nại của phiên bản trước và các tệp bằng chứng.
* Màn hình so sánh phiên bản hiện tại với phiên bản trước: đơn vị nào, tuyến nào đổi số và đổi bao nhiêu.
* Sao kê nào do đơn vị xác nhận, sao kê nào do hệ thống tự xác nhận.
* Ai đã duyệt, lúc nào, ở cấp nào.
* Danh sách việc chờ: kỳ đang chờ mình duyệt.

**Hành động**
| Hành động | Điều kiện | Kết quả |
|---|---|---|
| Duyệt | Đúng cấp, đúng vai trò, không phải người lập; tệp tùy chọn | Chuyển cấp hoặc `APPROVED` |
| Từ chối | Có lý do và ít nhất 1 tệp | `REJECTED` |

## 9. QUY ĐỊNH TÍNH LẠI VÀ QUẢN LÝ PHIÊN BẢN

**Được tính lại khi:**
1. Có sao kê bị nhà vận hành từ chối.
2. Kỳ bị người duyệt từ chối.
3. Hệ thống phát hiện dữ liệu đầu vào đã đổi.

**Không được tính lại khi:** kỳ đang `PENDING_APPROVAL`, `LEVEL_1_APPROVED` hoặc `APPROVED`. Muốn sửa kỳ đang chờ duyệt, người duyệt phải từ chối chính thức. Kỳ đã `APPROVED` chỉ sửa bằng kỳ điều chỉnh (chưa xây dựng).

**Đánh số:** phiên bản mới = phiên bản hiện tại + 1 (1, 2, 3...), không dùng số thập phân.

**Hệ quả của mỗi lần tính lại:**
* Bộ sao kê và dòng chi tiết của phiên bản cũ giữ nguyên, thành `SUPERSEDED`.
* Mọi nhà vận hành xác nhận lại bộ mới, kể cả đơn vị số không đổi. Thời hạn xác nhận 5 ngày tính lại từ đầu cho bộ sao kê mới.
* Mọi lượt duyệt của phiên bản cũ không còn giá trị. Duyệt lại từ cấp 1.
* Mã sao kê mang số phiên bản, ví dụ `...-V1`, `...-V2`.

## 10. MA TRẬN TỪ CHỐI

| Ai từ chối | Đối tượng | Lý do | Tệp đính kèm | Hệ quả |
|---|---|---|---|---|
| Kế toán nhà vận hành | Sao kê của đơn vị mình | Bắt buộc | **Bắt buộc** tối thiểu 1 tệp (PDF, DOCX, XLSX, CSV, PNG, JPG; 5 MB; tối đa 5 tệp) | Sao kê `DISPUTED`. Kỳ đứng ở `CALCULATED` đến khi tính lại |
| Người duyệt cấp 1 | Cả kỳ | Bắt buộc, tối đa 500 ký tự | **Bắt buộc** tối thiểu 1 tệp (PDF, DOCX, XLSX, CSV, PNG, JPG; 5 MB; tối đa 5 tệp) | Kỳ `REJECTED`. Tính lại, làm lại từ bước 3 |
| Người duyệt cấp 2 (Sở Giao thông Vận tải hoặc Sở Tài chính) | Cả kỳ | Bắt buộc, tối đa 500 ký tự | **Bắt buộc** tối thiểu 1 tệp (PDF, DOCX, XLSX, CSV, PNG, JPG; 5 MB; tối đa 5 tệp) | Như trên. Lượt duyệt của cấp 1 và của Sở còn lại không còn giá trị |
| Hệ thống (tự động) | Cả kỳ | "Dữ liệu đầu vào đã đổi" | Không có (không có người đính kèm) | Kỳ `REJECTED`. Tính lại |

Tệp đính kèm khi xác nhận hoặc duyệt (không phải từ chối): tùy chọn, cùng loại tệp và giới hạn như trên.

## 11. KIỂM SOÁT KÉP

| Cơ chế | Nội dung |
|---|---|
| Tách người lập và người duyệt | Người lập kỳ bị từ chối khi bấm duyệt hoặc từ chối kỳ mình lập |
| Mỗi người một lượt | Trong một phiên bản, một người chỉ duyệt một lượt; người duyệt phải khác nhau |
| Đúng vai trò, đúng đơn vị | Chỉ người có vai trò phù hợp và thuộc đúng loại đơn vị mới duyệt được cấp tương ứng. Cán bộ chỉ có quyền xem không duyệt được |
| Duyệt theo thứ tự cấp | Cấp 2 chỉ ghi nhận khi cấp 1 đã duyệt trong cùng phiên bản |
| Toàn vẹn dữ liệu | Kiểm dữ liệu đầu vào lúc trình và trước mỗi lượt duyệt |
| Khóa số | Từ lúc chờ duyệt, không thêm hoặc bớt sao kê và dòng chi tiết. Sau khi duyệt, số không sửa |
| Cách ly đơn vị | Kế toán nhà vận hành chỉ thấy sao kê và tệp của đơn vị mình |
| Tự xác nhận có dấu vết | Sao kê tự xác nhận được ghi riêng với người duyệt thấy rõ, không lẫn với sao kê do kế toán xác nhận |
| Cấu hình người duyệt | Ai phải duyệt lấy từ bảng cấu hình, chỉ đổi qua đợt cập nhật hệ thống, không có màn hình tự sửa |

## 12. VÍ DỤ MINH HỌA

Các số dưới đây lấy từ SRS, không tính lại.

**Ví dụ 1. Vé 300.000 đ, vé đa phương thức.** Trọng số metro 651.200, buýt 250.800. Tiền chia: metro 216.585 đ, buýt 83.415 đ, cộng lại đúng 300.000 đ.

**Ví dụ 2. Vé 500.000 đ, một cửa sổ.** Buýt 20 lượt, 50 km; metro 10 lượt, 40 km. Tiền chia: buýt 209.924 đ, metro 290.076 đ, cộng lại đúng 500.000 đ. Sao kê hiện buýt 20 lượt, 50 km; metro 10 lượt, 40 km.

**Ví dụ 3. Vé tháng 500.000 đ kích hoạt 15/10, hiệu lực 30 ngày.** Rơi vào hai tháng: tháng 10 có 17 ngày, tháng 11 có 13 ngày. Phần tiền: tháng 10 là 283.333 đ, tháng 11 là 216.667 đ, tổng 500.000 đ. Mỗi phần vào kỳ của tháng đó.

**Ví dụ 4. Một vòng đầy đủ có khiếu nại.**
1. Người lập mở kỳ tháng 10, tính. Có sao kê Transerco phiên bản 1 và Metro phiên bản 1.
2. Transerco xác nhận. Metro từ chối, ghi lý do và đính kèm bảng đối soát.
3. Kỳ đứng ở `CALCULATED`. Người lập đọc lý do, sửa nguồn, tính lại. Phiên bản 2 ra đời. Hai sao kê phiên bản 1 thành `SUPERSEDED`.
4. Cả hai đơn vị xác nhận phiên bản 2.
5. Người lập trình duyệt. Cấp 1 duyệt. Sở Giao thông Vận tải duyệt. Kỳ `APPROVED`, sao kê thành `FINAL`.

**Ví dụ 4b. Đơn vị im lặng.** Kỳ tháng 10 tính xong, Transerco xác nhận ngay. Metro không trả lời. Hết thời hạn xác nhận 5 ngày, sao kê Metro tự chuyển `AUTO_CONFIRMED`. Người lập trình duyệt được, người duyệt thấy rõ sao kê Metro là tự xác nhận.

**Ví dụ 5. Cấp 2 từ chối.** Cấp 1 duyệt phiên bản 1. Sở Giao thông Vận tải từ chối, ghi lý do. Kỳ `REJECTED`. Người lập tính lại thành phiên bản 2. Lượt duyệt cấp 1 của phiên bản 1 không còn giá trị; phải duyệt lại cấp 1 trước khi cấp 2 duyệt.

## 13. QUYẾT ĐỊNH ĐÃ CHỐT VÀ NỘI DUNG CÒN LẠI

### 13.1. Quyết định đã chốt

Tám điểm dưới đây có trong tài liệu "Quy trình nghiệp vụ và đặc tả hệ thống bù trừ và phân bổ doanh thu liên thông Bus - Metro" nhưng khác thiết kế hiện tại của dự án. Người phụ trách (Kiên) đã chốt như sau. Tài liệu này đã viết theo các quyết định đó.

| # | Nội dung | Phương án | Quyết định | Thiết kế và SRS hiện tại |
|---|---|---|---|---|
| 1 | Đơn vị im lặng không xác nhận | **C** | Quá thời hạn xác nhận **5 ngày** (tăng từ 48 giờ làm việc theo yêu cầu) tính từ lúc sao kê được sinh thì sao kê tự xác nhận (`AUTO_CONFIRMED`), có đồng hồ đếm ngược | Chưa có. Kỳ chờ vô hạn (srs-08 UP-CLR-14, Q16) |
| 2 | Tách khoản tranh chấp (carve-out) | **A** | Giữ nguyên: một sao kê bị từ chối thì cả kỳ chờ đến khi tính lại | Khớp (Q98) |
| 3 | Xác nhận nhanh khi tính lại | **A** | Giữ nguyên: mọi đơn vị xác nhận lại bộ sao kê mới | Khớp (srs-08 §3.3) |
| 4 | Tệp đính kèm | Bổ sung DOCX, XLSX, CSV | PDF, DOCX, XLSX, CSV, PNG, JPG; 5 MB mỗi tệp; 5 tệp mỗi lần. Từ chối: bắt buộc tối thiểu 1 tệp, cho cả nhà vận hành và người duyệt. Xác nhận, duyệt: tệp tùy chọn | Chỉ nhà vận hành, chỉ PDF, PNG, JPG, tệp tùy chọn, từ chối DOCX (UP-CLR-29). Người duyệt chưa có chỗ lưu tệp |
| 5 | Báo cáo so sánh hai phiên bản | **B** | Có màn hình so sánh cho người lập kỳ, người duyệt và nhà vận hành (của đơn vị mình) | Chưa có. Không cần thêm bảng, đọc từ hai bộ dòng kỳ |
| 6 | Thông báo khi kỳ đổi trạng thái | **B** | Danh sách việc chờ theo vai trò. Không gửi thư, tin nhắn | Chưa có (thông báo thuộc domain 09, ngoài phạm vi) |
| 7 | Tên cơ quan cấp 2 | Đổi | **Sở Giao thông Vận tải** | Thiết kế, SRS, vai trò, loại tổ chức và tài khoản mẫu vẫn ghi Sở Xây dựng |
| 8 | Chữ ký số điện tử của người duyệt | Hoãn | Tạm thời chưa làm | Khớp (ngoài phạm vi) |

Muốn đưa các quyết định 1, 4, 5, 6, 7 vào code phải làm theo quy tắc đổi thiết kế của dự án: ghi vào nhật ký thay đổi thiết kế của domain 08, SRS (srs-08), SPECS.md và DELIVERY.md. Cụ thể:
- **Mục 1:** thêm trạng thái sao kê `AUTO_CONFIRMED`, mốc thời gian và việc tự chạy; sửa điều kiện trình duyệt (UP-CLR-14) và trạng thái `FINAL`.
- **Mục 4:** thêm nơi lưu tệp cho lượt xác nhận, duyệt, từ chối của người duyệt; nới loại tệp; đổi "tùy chọn" thành "bắt buộc" khi từ chối (UP-CLR-29).
- **Mục 7:** đổi vai trò, loại tổ chức, tài khoản mẫu và quyền duyệt cấp 2.

### 13.2. Chi tiết của quyết định 1 (đã chốt)

| # | Câu hỏi | Quyết định |
|---|---|---|
| a | Cách tính ngày làm việc (thứ bảy, chủ nhật, ngày lễ) | Tạm thời trong phạm vi đồ án chưa tính và chưa làm lịch làm việc. Hạn xác nhận tính 5 ngày liên tục theo lịch, không loại trừ ngày nghỉ, lễ. Khi có lịch làm việc sẽ đổi sang ngày làm việc |
| a2 | Số ngày cụ thể | **5 ngày**, cố định cho mọi đơn vị (thay cho khoảng 3 đến 5) |
| b | Tính từ mốc nào | Từ lúc sao kê được sinh (kỳ `CALCULATED`) |
| c | Tính lại thì hạn thế nào | Bộ sao kê mới có thời hạn 5 ngày mới |
| d | Đơn vị có từ chối được sau khi đã tự xác nhận không | Không. Muốn sửa phải do người duyệt từ chối kỳ rồi tính lại |

Ghi chú: "5 ngày liên tục theo lịch" ở dòng a là cách tôi hiểu câu "chưa tính / làm với case này". Nếu bạn muốn hiểu khác (ví dụ vẫn tính ngày làm việc nhưng chưa xử lý ngày lễ), sửa dòng này.

### 13.3. Ngoài phạm vi

Ghi là "thiết kế, chưa xây dựng": dung sai tự xử lý chênh lệch nhỏ, giao dịch trễ sang kỳ sau, tách khoản tranh chấp, chữ ký số điện tử (tạm thời chưa làm), lệnh chuyển tiền, tích hợp ngân hàng và Kho bạc, kỳ điều chỉnh, doanh thu thẻ miễn phí, giải quyết tranh chấp chính thức.

**Ghi chú về nguồn:** tài liệu gốc người dùng gửi bị cắt cụt từ đầu mục 9, nên chưa đối chiếu mục 9 (phần còn lại) đến mục 12. Sẽ đối chiếu tiếp khi có bản đầy đủ.
