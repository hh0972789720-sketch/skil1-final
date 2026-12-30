# ForgeItems v1.0.0

Plugin vật phẩm RPG dành cho **Paper / Spigot 1.21.1** (Java 21), thiết kế theo kiến trúc tương thích MMOItems.

## Tính năng tích hợp đầy đủ
- **Hệ thống Item Types & Template**: Hỗ trợ 20 loại vật phẩm (`SWORD`, `AXE`, `STAFF`, `BOW`, `ARMOR`, `GEM_STONE`, `CONSUMABLE`, `MATERIAL`, ...).
- **Chỉ số động (Range Rolls)**: Hỗ trợ khoảng ngẫu nhiên `min-max` (ví dụ `attack-damage: 28-36`), lưu trực tiếp trong PersistentDataContainer (NBT).
- **14 Kỹ năng (Abilities)**: `CIRCULAR_SLASH`, `FIREBALL`, `BLINK`, `METEOR`, `LIGHTNING_BEAM`, `HEALING_WAVE`, `FROST_BOLT`, `LIFE_ENDER`, `EARTHQUAKE`, `SHADOW_VEIL`, `STARFALL`, `BLACK_HOLE`, `VAMPIRISM`, `TAUNT`.
- **Ngọc khảm (Gem Stones)**: Kéo thả trực tiếp viên ngọc lên trang bị trong túi đồ để khảm.
- **Nâng cấp trang bị (+1 .. +Max)**: Kéo thả đá nâng cấp hoặc dùng lệnh `/fi upgrade`.
- **Bộ trang bị (Item Sets)**: Tự động tính toán số món đang mặc và kích hoạt bonus chỉ số/hiệu ứng/kỹ năng.
- **Trạm chế tạo (Crafting Stations)**: GUI chế tạo có thời gian chờ, tiêu hao nguyên liệu Vanilla & ForgeItems, hỗ trợ Vault.
- **Tích hợp sẵn**: PlaceholderAPI (`%fi_mana%`, `%fi_stamina%`, `%fi_stat_<STAT>%`), Action Bar Stats, màu Hex `&#RRGGBB`.

## Cách biên dịch ra file `.jar`
1. Cài đặt **JDK 21** và **Apache Maven 3.9+**.
2. Giải nén thư mục dự án và mở Terminal tại thư mục chứa `pom.xml`.
3. Chạy lệnh:
   ```bash
   mvn clean package
   ```
4. Lấy file `target/ForgeItems-1.0.0.jar` bỏ vào thư mục `plugins/` trên server và khởi động lại.

## Lệnh chính
- `/fi browse` — Mở GUI duyệt toàn bộ vật phẩm
- `/fi give <type> <id> [player] [amount]` — Trao vật phẩm cho người chơi
- `/fi edit <type> <id>` — Mở GUI chỉnh sửa nhanh
- `/fi stations open <station-id>` — Mở trạm chế tạo
- `/fi upgrade [level]` — Nâng cấp vật phẩm đang cầm
- `/fi reload` — Tải lại toàn bộ file YAML
- `/fi list [type]` — Xem danh sách vật phẩm đã tải
- `/fi debug` — Xem tổng chỉ số RPG hiện tại của bản thân
