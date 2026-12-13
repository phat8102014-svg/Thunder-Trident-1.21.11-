# Đinh Ba Sấm Sét (Fabric 1.21.11)

## Build ra .jar (máy tính, cần JDK 25 và có mạng)
- Windows: mở terminal trong thư mục này, chạy `gradlew.bat build`
- macOS/Linux: `sh gradlew build`

Lấy file `build/libs/thundertrident-1.0.0.jar` (không lấy file -sources), bỏ vào thư mục `mods` cùng với Fabric API.

## Trong game
- Lấy ở tab Combat (creative) hoặc: `/give @s thundertrident:thunder_trident`
- Chuột phải: phóng đinh ba, sóng thần đi theo; chạm đất/sinh vật thì hết sóng và 5 tia sét giáng xuống.
- Đánh thường: 20% sét, 15% lửa.
- G: cưỡi sóng cao 5 block trong 15 giây (cầm Đinh Ba Sấm Sét).
- J: giáp đinh ba, giảm 50% sát thương trong 15 đòn (cầm đinh ba thường hoặc đinh ba của mod).
- Công thức (bàn chế tạo):
  Kim cương | Cột thu lôi | Kim cương
  trống | Đinh ba | trống
  trống | Breeze Rod | trống
