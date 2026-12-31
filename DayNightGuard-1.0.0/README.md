# DayNightGuard v1.0.0

Plugin Minecraft Paper / Spigot (1.21.1, Java 21) quản lý chu kì **Sáng 20 phút / Tối 20 phút lặp lại** kết hợp tự động **bật/tắt rơi đồ khi chết**.

## Chức năng chính
- **Khi trời tối**: Hiện thông báo chữ đỏ (&c&lTRỜI ĐÃ TỐI NGUY HIỂM) lên màn hình / khung chat, phát âm thanh cảnh báo và **bật rơi đồ khi chết**.
- **Khi trời sáng**: Hiện thông báo chữ vàng (&e&lNGUY HIỂM ĐÃ QUA AN TOÀN) lên màn hình / khung chat và **tắt rơi đồ khi chết** (giữ nguyên đồ trong túi).
- **Chu kì lặp lại chính xác**: Tắt `doDaylightCycle` mặc định để đồng bộ đúng **20 phút ban sáng → 20 phút ban tối**, chuyển mặt trời/mặt trăng mượt mà.
- **Bảo vệ khi chết**: Ghi đè trực tiếp cả `PlayerDeathEvent` và `GameRule.KEEP_INVENTORY`.
- **BossBar đếm ngược** (bật/tắt trong `config.yml`).

## Cách build ra file `.jar`
1. Cài đặt **JDK 21** và **Apache Maven 3.9+**.
2. Giải nén thư mục dự án và mở Terminal tại nơi có `pom.xml`.
3. Chạy:
   ```bash
   mvn clean package
   ```
4. Copy file `target/DayNightGuard-1.0.0.jar` vào thư mục `plugins/` trên server và khởi động lại.

## Lệnh sử dụng
- `/daynight status` — Xem trạng thái pha hiện tại, thời gian còn lại và luật rơi đồ
- `/daynight day` — Chuyển ngay sang ban sáng (cần quyền `daynight.admin`)
- `/daynight night` — Chuyển ngay sang ban tối (cần quyền `daynight.admin`)
- `/daynight pause` — Tạm dừng chu kì (admin)
- `/daynight resume` — Tiếp tục chu kì (admin)
- `/daynight reload` — Tải lại `config.yml` (admin)

## Lệnh vật phẩm đặc biệt (hỗ trợ thời gian xuất hiện riêng cho từng ID)
1. **Thêm vật phẩm (bắt buộc cầm vật phẩm trên tay chính):**
   - `/themvatphamdacbiet set 111 111 111 kiem_ca_voi 40p`
   - Hoặc viết gọn: `/themvatphamdacbiet set 111.111.111 kiem_ca_voi 40` *(số trần = phút; hỗ trợ `30s`, `40p`, `40m`, `1h`)*
   - Nếu bỏ trống thời gian sẽ dùng mặc định **40 phút** trong `config.yml`.
   - Lưu đúng vật phẩm đang cầm (giữ nguyên tên, lore, phù phép, CustomModelData & dữ liệu MMOItems/ForgeItems) theo **ID**, **tọa độ** và **thời gian xuất hiện riêng**.
2. **Xem danh sách bằng GUI:**
   - `/vatphamdacbiet gui` — Mở rương 54 ô hiển thị tất cả vật phẩm đặc biệt (ID, tọa độ, chu kì và đếm ngược từng món).
   - Chuột trái: dịch chuyển tới tọa độ rơi · Chuột phải: thả rơi ngay · Shift + Chuột phải: xóa.
3. **Xóa vật phẩm theo ID:**
   - `/vatphamdacbiet soa <id>` (cũng hỗ trợ `/vatphamdacbiet xoa <id>`)
4. **Lệnh phụ hữu ích:**
   - `/vatphamdacbiet list` — Xem nhanh trong khung chat (kèm chu kì & đếm ngược)
   - `/vatphamdacbiet spawn [id]` — Thả rơi ngay tất cả hoặc 1 ID
   - `/vatphamdacbiet time` — Xem đếm ngược từng vật phẩm
   - `/vatphamdacbiet clear` — Xóa toàn bộ danh sách
