Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-104
Nguồn tham chiếu: `.vibe/UNI-104/SPECS.md`, `docs/database/02-organization-network.md` §4.8/§4.11, `docs/specs/bao/00-module-do.md` §6

# Chương 1 — Cơ sở: UX ngữ cảnh cổng `/gate` (UNI-104)

## 1.1 Khảo sát

Màn cổng sau UNI-71/100/101 đã chọn tuyến–điểm–chiều–thiết bị và quẹt QR, nhưng danh sách điểm lọc theo loại (`BUS_STOP` / `METRO_STATION`) chứ không theo membership tuyến (`tblRouteVariantStop`). Nhân viên còn chọn tay thiết bị AFC trong cả danh mục và có thêm chế độ «Một lần quẹt» song song với chuyến lên→xuống.

## 1.2 Mô tả bài toán

UNI-104 chỉnh UX `/gate` (Answers Q1–Q7: b,a,a,a,a,a,a): sau khi chọn **mọi** tuyến, chỉ hiện điểm thuộc `GET /routes/{id}/stop-sequence`; chọn điểm thì tự gắn thiết bị AFC ACTIVE theo `tblAfcDevice.StopId` (ô read-only; nhiều device → `deviceId` nhỏ nhất; 0 device → Alert); bỏ tab một lần quẹt, chỉ giữ luồng quẹt lên rồi xuống. Chỉ frontend; không đổi `POST /taps` hay camera.

## 1.3 Tính cấp thiết

Sai điểm / sai thiết bị làm lệch OD và cước demo; chọn device tay gây rối khi mỗi điểm đã có thiết bị seed.

## 1.4 Công nghệ

Next.js App Router, Ant Design Form/Select/Input, i18n vi/en. Tái sử dụng API catalog đã có (UNI-59). Không thư viện npm mới.

**Kết đoạn.** Task thu hẹp thao tác cổng theo đúng quan hệ tuyến–điểm–thiết bị trong thiết kế mạng.
