# CaVoiUltimateSkills

Plugin kỹ năng tối thượng cho máy chủ **Minecraft Paper 1.21.11** (Java 21).

## Cơ Chế Gắn & Kích Hoạt (Bắt Buộc)

- **Gắn skill bằng lệnh `/skill <tên skill> [1-5]`** (hoặc bấm trong GUI `/skill`).
- **Hệ thống 1–5 sao**: Cấp sao càng cao thì sát thương kỹ năng càng mạnh (`1★ = 1.00×`, `2★ = 1.35×`, `3★ = 1.75×`, `4★ = 2.20×`, `5★ = 2.80×`). Riêng **Vô Lượng Không Sứ** tăng thêm thời gian quá tải nhận thức theo sao.
- **Gắn được lên TẤT CẢ các vật phẩm** (kiếm, rìu, cúp, gậy, khối đất, thức ăn, cung, nỏ, vật phẩm bất kỳ... chỉ cần không phải tay trống). Có thể bật lại giới hạn chỉ vũ khí trong `config.yml` (`binding.require-weapon-in-hand: true`).
- **Chỉ chuột phải mới kích hoạt skill** trên vật phẩm đã được gắn. Vật phẩm thường chưa gắn skill sẽ **không** tự kích hoạt kỹ năng.

### Danh Sách Lệnh Gắn Skill

| Lệnh | Tác dụng |
| --- | --- |
| `/skill vankiem [1-5]` | Gắn **Vạn Kiếm Quy Tông** (1–5 sao) |
| `/skill thiendao [1-5]` | Gắn **Thiên Đạo Giáng Lâm** (1–5 sao) |
| `/skill thuctu [1-5]` | Gắn **Thức Tử** (1–5 sao) |
| `/skill voluong [1-5]` | Gắn **Vô Lượng Không Sứ** (1–5 sao) |
| `/skill phucma [1-5]` | Gắn **Phục Ma Ngự Trù Tử** (1–5 sao) |
| `/skill tethien [1-5]` | Gắn **Tề Thiên** (1–5 sao) |
| `/skill tethien2 [1-5]` | Gắn **Tề Thiên 2** (1–5 sao) |
| `/skill thienthach [1-5]` | Gắn **Thiên Thạch Giới** (1–5 sao) |
| `/skill hoden [1-5]` | Gắn **Hố Đen** (1–5 sao) |
| `/skill bijan [1-5]` | Gắn **Sa Mạc Thần Thú** (1–5 sao) |
| `/skill flo [1-5]` | Gắn **Hào Hoa** (1–5 sao) |
| `/skill kon [1-5] [kiểu]` | Gắn **Quỷ Cáo** (1–5 sao) |
| `/skill longkich [1-5] [kiểu]` | Gắn **Long Kích** (1–5 sao) |
| `/skill saobang [1-5] [kiểu]` | Gắn **Mưa Sao Băng** (1–5 sao) |
| `/skill recay [1-5] [kiểu]` | Gắn **Mộc Độn: Rễ Cây Trói Buộc** (1–5 sao, vùng 20×20 trói 10s) |
| `/skill rasen [1-5] [kiểu]` | Gắn **Phong Độn: Rasenshuriken** (1–5 sao, ném cầu gió nổ lốc xoáy) |
| `/skill thuylong [1-5] [kiểu]` | Gắn **Thủy Long Quyền** (1–5 sao, rồng nước uốn lượn) |
| `/skill thienthu [1-5] [kiểu]` | Gắn **Thiên Thủ Quan Âm** (1–5 sao, 12 bàn tay vàng liên hoàn) |
| `/skill songthan [1-5] [kiểu]` | Gắn **Hải Thần: Sóng Thần** (1–5 sao, sóng thần cuốn trôi) |
| `/skill aoanh [1-5] [kiểu]` | Gắn **Ảo Ảnh Phân Thân** (1–5 sao, lướt dư ảnh bùng nổ) |
| `/skill loiphat [1-5] [kiểu]` | Gắn **Lôi Phạt** (1–5 sao, tia sét khổng lồ gây choáng) |
| `/skill remove [kiểu]` | Gỡ kỹ năng khỏi vật phẩm (bỏ trống để gỡ tất cả) |
| `/skill` hoặc `/skill gui` | Mở GUI 27 ô xem thông số & gắn nhanh vào vật phẩm đang cầm |
| `/skill reload` | Tải lại `config.yml` và `skills.yml` (Admin) |
| `/skill toggle <skill>` | Bật/tắt nhanh từng kỹ năng (Admin) |
| `/skill resetcd [player]` | Xóa cooldown cho người chơi (Admin) |
| `/skin gui` (hoặc `/skin`) | Mở **GUI 54 ô xem trước model 3D** & bấm chọn trực tiếp (phân trang, nút gỡ skin, giữ nguyên mọi skill) |
| `/skinitem kimcobong` | Đổi ngoại hình vật phẩm đang cầm thành **Kim Cô Bổng Hoàng Kim** (bản lớn, cán dày — giữ nguyên mọi skill đã gắn) |
| `/skinitem <tên_vũ_khí>` | Đổi sang bất kỳ mẫu nào trong **40 vũ khí 3D đã lọc** (VD: `/skinitem darkinscythe`, `/skinitem cruciblesword`, `/skinitem caelestis`, `/skinitem excalibur`) |
| `/skinitem list [trang]` | Xem danh sách 41 skin vật phẩm theo từng trang (12 skin/trang) |
| `/skinitem search <từ_khóa>` | Tìm nhanh skin theo tên (VD: `/skinitem search scythe`, `/skinitem search soul`) |
| `/skinitem remove` | Gỡ skin, trả lại ngoại hình vật phẩm gốc |

> **4 kiểu kích hoạt (`[kiểu]`):** `chuotphai` (mặc định), `chuottrai`, `ngoichuotphai`, `ngoichuottrai` — có thể gắn **tối đa 4 kỹ năng khác nhau** trên cùng 1 vật phẩm!
>
> **Cài ngoại hình `/skinitem`:** Thư mục `resourcepack/` trong `skil1.zip` (hoặc nút **Tải Resource Pack .ZIP** riêng) đã tích hợp đầy đủ **Kim Cô Bổng Hoàng Kim + 40 model vũ khí 3D đã lọc + 59 texture PNG + 19 hiệu ứng động `.png.mcmeta`** dưới namespace `cavoi:`, sẵn sàng chạy trên Paper 1.21.4–1.21.11 mà không đụng đồ gốc Minecraft.

## Cách Xuất Ra File `.jar` (Cực Nhanh)

### Cách 1: Double-click `build.bat` (Windows) hoặc chạy `./build.sh` (Linux/Mac)
1. Cài **JDK 21** và **Apache Maven**.
2. Giải nén thư mục dự án này.
3. Nhấp đúp `build.bat` (Windows) hoặc chạy `mvn clean package`.
4. Lấy file `target/skil1.jar` thả vào thư mục `plugins/` của server Paper 1.21.11.

### Cách 2: Không cần cài Java/Maven (GitHub Actions)
1. Tạo 1 repository mới trên GitHub và upload toàn bộ thư mục dự án đã giải nén.
2. Vào tab **Actions** → chạy workflow **Build skil1 JAR**.
3. Sau ~20 giây, tải file **`skil1.jar`** ở mục Artifacts!

> **Lưu ý về phiên bản Paper API:** `pom.xml` mặc định dùng `1.21.11-R0.1-SNAPSHOT`. Nếu kho PaperMC Maven báo không tìm thấy bản đó, chỉ cần sửa dòng `<paper.api.version>` trong `pom.xml` sang bản tương ứng (ví dụ `1.21.4-R0.1-SNAPSHOT` hoặc `1.21.8-R0.1-SNAPSHOT`).
