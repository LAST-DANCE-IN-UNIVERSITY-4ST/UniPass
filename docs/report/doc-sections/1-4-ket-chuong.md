Chương I nêu bài toán, nhóm thực hiện và các công cụ, công nghệ được chọn. Từ 01/09/2026, vé đa phương thức của Hà Nội dùng chung cho xe buýt có trợ giá và hai tuyến metro 2A, 3.1. Vì một vé được chia cho nhiều đơn vị vận hành, bù trừ doanh thu là bài toán lõi. Tổng các phần chia phải bằng đúng giá vé đã bán, tính đến từng đồng (mục 1.1).

Nhóm có ba thành viên và chia công việc theo dòng tiền. Tuấn Anh phụ trách thu tiền và phân bổ DTi. Bảo phụ trách đo chuyến đi. Kiên phụ trách kỳ bù trừ, sao kê và duyệt hai cấp (mục 1.2).

Nhóm dùng Git và GitHub để quản lý mã nguồn, Jira để theo dõi công việc, và Docker Compose để chạy cả hệ thống trên một máy. Backend dùng Java 21 với Spring Boot 3.4, giao diện web dùng Next.js 16, cơ sở dữ liệu dùng PostgreSQL 16 (mục 1.3).

Ba lựa chọn trong mục 1.3.2 quyết định cách hệ thống được xây dựng. Thứ nhất, sản phẩm là một trang web chạy được trên cả điện thoại và máy tính. Thứ hai, công thức giá, tạm giữ cước và chia DTi chỉ nằm trong Spring Boot. Thứ ba, số tiền là số nguyên VND và cự ly là mét. Chương II phân tích và thiết kế hệ thống trên các lựa chọn này.
