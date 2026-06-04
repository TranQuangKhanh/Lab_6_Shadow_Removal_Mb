╔══════════════════════════════════════════════════════════╗
║      ShadowRemoval — Hướng dẫn Setup                    ║
╚══════════════════════════════════════════════════════════╝

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
MỞ & BUILD (VS Code)
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

  VS Code → File → Open Folder → ShadowRemoval

  Terminal:
    Windows:   .\gradlew installDebug
    Mac/Linux: ./gradlew installDebug

  OpenCV 4.9.0 tự tải qua Maven — KHÔNG cần cài SDK tay!

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
CÁCH DÙNG APP
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

  1. Nhấn "📁 Load" → chọn ảnh sách/tài liệu có bóng đổ
  2. Nhấn "☀ Remove Shadow" → đợi vài giây
  3. Ảnh sau khi xử lý hiện lên — bóng đổ được loại bỏ

  Các nút khác để demo thêm:
    Grayscale  → chuyển ảnh sang đen trắng
    Blur       → làm mờ (Gaussian Blur)
    Edges      → phát hiện cạnh (Canny)
    Reset      → về lại ảnh gốc

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
THUẬT TOÁN XÓA BÓNG ĐỔ (theo hint lab)
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

  File: ShadowRemoveFilter.java

  1. Chuyển ảnh BGR → HSV
  2. Tách kênh V (Brightness)
  3. Với kênh V:
     a. Dilate kernel 7×7  → làm sáng toàn ảnh
     b. MedianBlur ksize=21 → làm mờ bóng đổ
     c. absdiff             → lấy hiệu
     d. bitwise_not         → đảo ngược
     e. normalize 0–255     → chuẩn hóa độ sáng
  4. Merge H + S + V_mới
  5. Chuyển ngược HSV → BGR → Bitmap

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
CẤU TRÚC FILE
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

  ShadowRemoval/
  ├── app/src/main/
  │   ├── java/com/example/shadowremoval/
  │   │   ├── MainActivity.java        ← load ảnh + 5 nút filter
  │   │   └── ShadowRemoveFilter.java  ← thuật toán OpenCV
  │   ├── res/layout/activity_main.xml
  │   └── AndroidManifest.xml
  └── app/build.gradle  ← OpenCV 4.9.0 qua Maven
