# AAMaKer — Chạy Mọi Ứng Dụng Trên Android Auto

<p align="center">
  <a href="README.md">English</a> | <strong>Tiếng Việt</strong>
</p>

**AAMaKer** là công cụ tất cả trong một tích hợp **Hệ điều hành CAR OS**, trình **Patch APK Android Auto** và trình **Cài đặt giả lập nguồn Google Play**. Ứng dụng cho phép bạn thay thế hoàn toàn Google Android Auto bằng **CAR OS** mã nguồn mở tích hợp sẵn (dựa trên AARE), mở khóa ứng dụng Android Auto bên thứ ba, chạy mọi ứng dụng Android thông thường (bản đồ, trình duyệt, bảng thông tin, game và ứng dụng video/media thử nghiệm) trực tiếp lên màn hình ô tô, đồng thời vượt qua các giới hạn nguồn cài đặt và giới hạn khi lái xe.

> [!WARNING]
> **Lưu ý an toàn & tính năng xem video thử nghiệm:** Mọi tính năng phát video và xem đa phương tiện trên Android Auto / CAR OS đều chỉ mang tính **thử nghiệm** và **tuyệt đối không khuyến khích sử dụng khi đang lái xe**. Không bao giờ xem video hoặc thao tác với các ứng dụng gây xao nhãng khi đang điều khiển phương tiện — chỉ sử dụng khi xe đã đỗ an toàn.

---

## 📱 Ảnh chụp màn hình

<p align="center">
  <img src="screenshots/apps_list.jpg" alt="Danh sách ứng dụng" width="23%" />
  &nbsp;
  <img src="screenshots/patch_and_install.jpg" alt="Màn hình Patch & Cài đặt" width="23%" />
  &nbsp;
  <img src="screenshots/car_stage.jpg" alt="Màn hình Car Stage" width="23%" />
  &nbsp;
  <img src="screenshots/environment_status.jpg" alt="Trạng thái môi trường" width="23%" />
</p>

<p align="center">
  <img src="screenshots/car_split_screen.jpg" alt="Chia đôi màn hình Android Auto & Điều khiển trên xe" width="92%" />
  <br />
  <em>Giao diện Android Auto trên xe: Chiếu chia đôi 2 ứng dụng kèm thanh điều khiển trực quan (tỷ lệ 50:50 / 60:40 / 70:30, đổi vị trí 2 khung, nút Back độc lập, bật/tắt âm thanh và chỉnh DPI).</em>
</p>

---

## ✨ Tính năng nổi bật

### 🖥️ CAR OS tích hợp sẵn (Thay thế Android Auto mã nguồn mở)
AAMaKer tích hợp sẵn nhân **CAR OS** (`:aare-runtime` + `:core-aap`) có thể thay thế hoàn toàn Google Android Auto qua **cáp USB (AOA)** và tùy chọn **Không dây (Bluetooth + Wi-Fi)**. Bạn có thể chọn **3 chế độ kết nối xe** ngay trong tab **Car OS**:

1. **Google Android Auto (Chế độ tiêu chuẩn):** Giữ nguyên Google Android Auto (`com.google.android.projection.gearhead`) để kết nối xe, chạy song song Car Stage chia đôi màn hình, AnyAuto và các ứng dụng đã patch.
2. **CAR OS (Thay thế hoàn toàn Android Auto):** Thay thế Android Auto qua cáp USB (có thể bật thêm kết nối không dây Bluetooth + Wi-Fi). Bao gồm:
   - Launcher riêng trên xe, tự động đưa **toàn bộ ứng dụng trên điện thoại** lên màn hình xe (kể cả app không hỗ trợ Android Auto như YouTube, trình duyệt, Zalo, bản đồ, game…) qua Shizuku, Root hoặc Local Wireless ADB
   - Hỗ trợ ứng dụng `CarAppService`, nhạc Media3, thông báo, dữ liệu xe/OBD2, Nhà thông minh và thanh điều hướng/Dock tự ẩn tối giản
   - **Chia đôi màn hình 2 ứng dụng:** Chạy song song 2 app cùng lúc qua nút Chia màn hình trên thanh Dock cố định hoặc nhấn giữ biểu tượng ứng dụng (hỗ trợ tỷ lệ 1/3 - 1/2 - 2/3 và đổi vị trí 2 khung)
   - **Cho phép dùng ứng dụng khi xe di chuyển:** Bỏ giới hạn đỗ xe để ứng dụng điện thoại thông thường và bàn phím không bị tạm dừng khi xe lăn bánh
   - **Xem trước giao diện xe trực tiếp:** Mở cửa sổ mô phỏng màn hình ô tô ngay trên điện thoại mà không cần cắm xe
3. **CAR OS Direct Stage (100% Toàn màn hình):** Dùng giao thức USB & mTLS của CAR OS nối thẳng vào `CarStageSplitCompositor` toàn màn hình 100% (không thanh Dock, hỗ trợ cảm ứng đa điểm gốc).

Các công cụ hỗ trợ CAR OS đi kèm:
- **Tự động đóng băng Google Android Auto:** Dùng Root, Shizuku hoặc Local ADB tạm tắt `com.google.android.projection.gearhead` khi bật CAR OS để tránh tranh chấp cáp USB, và tự động bật lại khi bạn chuyển về Google Android Auto.
- **Quản lý chứng chỉ xác thực xe (mTLS):** Màn hình zin theo xe kiểm tra chứng chỉ **Google Automotive Link** khi bắt tay TLS 1.2. AAMaKer hỗ trợ trích xuất trực tiếp từ Android Auto đang cài trên máy, tải bản mới nhất trực tuyến hoặc nhập từ file APK / PEM.
- **Tương thích kết nối không dây:** Hỗ trợ 3 chế độ bắt tay `Tự động`, `Màn zin / Tích hợp` và `USB Box / Adapter` (AAWireless, Carlinkit, Ottocast…), kèm tính năng tự kết nối nền qua Bluetooth Companion.

### 🚗 Trình khởi chạy mọi ứng dụng & Car Stage tích hợp sẵn (Không cần Patch)
- **Android Auto All-App Launcher:** AAMaKer đăng ký trực tiếp như một ứng dụng Android Auto (`AnyAutoService`), cho phép mở các ứng dụng đã cài trên điện thoại ngay trên màn hình xe **mà không cần patch hay cài thêm APK riêng**. Dùng bộ chọn trong tab **Environment** để tìm và chọn đúng những app muốn hiển thị.
- **Car Stage (Không gian chia đôi màn hình chuyên dụng):** Giao diện sân khấu riêng trên xe (`CarStageCarAppService`) với tab **Car Stage** riêng để quản lý ứng dụng ghim, bố cục chia màn hình và chiếu `VirtualDisplay` quyền cao.
- **Local Wireless ADB tích hợp sẵn:** Bên cạnh Shizuku và Root, Car Stage và CAR OS tích hợp sẵn trình khách **Local Wireless ADB** với tính năng tự tìm cổng mDNS trên Android 11+ (`_adb-tls-connect._tcp.`) để chạy shell/ADB không dây mà không cần máy tính.

### 🛠️ 6 chế độ Patch & xử lý APK linh hoạt
- **Parked / Game Mode (Mặc định):** Chạy giao diện gốc của ứng dụng trực tiếp trên Android Auto (phù hợp Android 15+), tự động gộp Split APK thành 1 APK độc lập và chèn khai báo `CAR_LAUNCHER` / chế độ game.
- **Universal AA Wrapper:** Biến mọi ứng dụng Android thông thường thành app tương thích Android Auto bằng cách nhúng Car App Runtime DEX siêu nhẹ (chiếu `VirtualDisplay` + chuyển tiếp thao tác chạm).
- **Dual-Window / Chia đôi màn hình (Thử nghiệm):** Tạo trình khởi chạy kép chạy đồng thời 2 ứng dụng cạnh nhau trên Android Auto (ví dụ: Bản đồ + Video/Media). Hỗ trợ tỷ lệ chia sẵn (50:50, 60:40, 70:30, 40:60), đổi app phụ ngay trên xe, trộn âm thanh, chỉnh DPI và hoán đổi 2 khung. *(Lưu ý: Tính năng thử nghiệm, hoạt động ổn định nhất trên **máy đã Root** và **giữ màn hình điện thoại thức / không ngủ** để tránh Android bóp tiến trình nền).*
- **AnyAuto Shizuku Companion:** Tạo một APK companion nhẹ chiếu ứng dụng gốc lên Android Auto qua `VirtualDisplay` quyền Shizuku với tăng tốc GPU 60 FPS — **không chỉnh sửa hay ký lại APK gốc**, giữ nguyên chữ ký gốc, DRM và đăng nhập sinh trắc học.
- **Unlock Existing AA App:** Sửa metadata `automotive_app_desc.xml` và nhân bản/đổi tên gói (package name) để vượt qua danh sách đen của Android Auto đối với các app bên thứ ba đã có hỗ trợ AA sẵn.
- **Direct Install (Không Patch):** Giữ nguyên file APK/Split APK gốc và chữ ký số gốc, chỉ giả lập nguồn cài đặt là Google Play Store (`com.android.vending`).

### 📦 Bộ xử lý APK & Bundle nâng cao
- **Gộp Split APK & Bundle:** Tự động giải nén và gộp `.apks`, `.xapk`, `.apkm` (hoặc ứng dụng split đang cài) thành 1 file APK duy nhất đã ký, loại bỏ metadata split gây lỗi `INSTALL_FAILED_MISSING_SPLIT` và tích hợp tài nguyên OBB.
- **Tùy chỉnh Package Name & Tên hiển thị:** Đổi hoặc tạo ngẫu nhiên tên gói để cài song song với bản gốc (clone) hoặc né chặn tên gói, đồng thời tùy chỉnh tên ứng dụng hiển thị trên màn hình xe.
- **Chọn danh mục Car Launcher:** Phân loại ứng dụng đã patch vào **Navigation (Dẫn đường)**, **IoT / Dashboard**, **Media / Audio**, hoặc **POI (Điểm quan tâm)**.
- **Nâng cấp tương thích & phần cứng:**
  - **Dùng khi đang lái (`distractionOptimized`):** Bơm cờ cho phép hiển thị khi xe di chuyển vào các Activity.
  - **Hỗ trợ tay cầm (Gamepad):** Bơm cờ tương thích tay cầm và nới lỏng các ràng buộc `uses-feature` bắt buộc.
  - **Mở khóa màn hình rộng & xoay màn hình:** Cho phép ứng dụng xoay ngang và giãn đầy khung hình màn hình ô tô.
  - **Cầu nối cảm ứng (Touch Bridge):** Dịch vụ Accessibility Touch Bridge tích hợp sẵn và tùy chọn tiêm cảm ứng qua Root shell (`su`).

### 🚀 4 cơ chế cài đặt giả lập nguồn Google Play
Android Auto sẽ chặn ứng dụng cài ngoài (sideload) nếu không có nguồn cài đặt là Google Play Store (`com.android.vending`). AAMaKer hỗ trợ **4 chế độ cài đặt**:
1. **Shizuku (Khuyên dùng - Không Root):** Dùng quyền ADB (`UID 2000`) qua Shizuku để cài gói với nguồn Google Play chuẩn trên Android 11+.
2. **Root (Magisk / KernelSU / APatch):** Cài trực tiếp qua root shell (`pm install -i com.android.vending`) và tự động cấp quyền overlay/projection cần thiết.
3. **LSPosed / Xposed Module (Modern & Legacy API):** Hỗ trợ cả **Modern Xposed API (`libxposed` API 101/102)** (`GearheadModernXposedHook`) và API cũ (`GearheadXposedHook`, API 82/93). Hook vào Android Auto (`com.google.android.projection.gearhead`) và Google Play Services (`com.google.android.gms`) để vượt kiểm tra nguồn cài đặt, mở khóa `distractionOptimized`, giả lập phanh tay / tốc độ bằng 0 theo thời gian thực và đồng bộ trạng thái qua `LsposedBridge`.
4. **Cài đặt Session tiêu chuẩn (Non-Root):** Sử dụng API `PackageInstaller` Session của Android (phù hợp Android 10–13 khi kết hợp bật Developer Mode trên Android Auto).

### 🌍 Giao diện hiện đại & Đa ngôn ngữ
- Xây dựng bằng Jetpack Compose với giao diện tối OLED **Liquid Glass** kèm hiệu ứng khúc xạ shader AGSL theo thời gian thực.
- Hỗ trợ sẵn **11 ngôn ngữ**: Tiếng Anh, Tiếng Việt, Tiếng Trung (Giản thể), Tiếng Tây Ban Nha, Tiếng Hindi, Tiếng Ả Rập (RTL), Tiếng Bồ Đào Nha, Tiếng Nga, Tiếng Nhật, Tiếng Đức và Tiếng Pháp.

---

## 📋 Yêu cầu & Chuẩn bị

### 1. Yêu cầu hệ thống
- **Phiên bản Android:** Android 8.0 (API 26) trở lên (khuyên dùng Android 11+ cho Shizuku và Local Wireless ADB; hỗ trợ Android 15+ cho chế độ Parked/Game gốc).
- **Android Auto:** Đã cài đặt và cập nhật trên điện thoại (cũng dùng để trích xuất chứng chỉ mTLS cho chế độ CAR OS).

### 2. Bật "Nguồn không xác định" trong Android Auto (cho chế độ Google AA)
Trước khi các ứng dụng đã patch xuất hiện trên Google Android Auto, hãy bật Chế độ nhà phát triển trong Android Auto:
1. Mở **Cài đặt** trên điện thoại và tìm **Android Auto**.
2. Cuộn xuống cuối và chạm vào mục **Phiên bản (Version)** 10 lần để mở khóa Chế độ nhà phát triển.
3. Chạm vào menu ba chấm (**⋮**) ở góc trên bên phải và chọn **Cài đặt nhà phát triển (Developer settings)**.
4. Đặt **Chế độ ứng dụng (Application mode)** thành **Nhà phát triển (Developer)** và tích chọn **Nguồn không xác định (Unknown sources)**.

*(Mẹo: Bạn có thể mở nhanh Cài đặt Android Auto ngay trong tab **Environment** của AAMaKer).*

### 3. Chọn môi trường cấp quyền (Khuyên dùng)
Để giả lập nguồn Google Play, hiển thị toàn bộ ứng dụng điện thoại trên CAR OS và tự động đóng băng Google Android Auto:
- **Máy không Root:** Cài đặt và khởi chạy [**Shizuku**](https://shizuku.rikka.app/) (qua Gỡ lỗi không dây hoặc ADB máy tính), sau đó cấp quyền Shizuku trong tab **Environment** — hoặc ghép nối trình **Local Wireless ADB** tích hợp sẵn trong AAMaKer.
- **Máy đã Root:** Cấp quyền Superuser cho AAMaKer trong Magisk, KernelSU hoặc APatch.
- **Người dùng LSPosed:** Bật module **AAMaKer** trong LSPosed Manager, tích phạm vi (scope) gồm cả **Android Auto** (`com.google.android.projection.gearhead`) và **Google Play Services** (`com.google.android.gms`), sau đó khởi động lại máy hoặc buộc dừng cả 2 ứng dụng.

---

## 📥 Cài đặt

### Cách A: Cài file APK dựng sẵn
1. Tải bản `AAMaKer_*.apk` mới nhất từ trang Releases (hoặc thư mục build của bạn).
2. Cài đặt file APK lên thiết bị Android.
3. Mở **AAMaKer** và vào tab **Environment** để kiểm tra trạng thái Android Auto, Shizuku, Root hoặc LSPosed.

### Cách B: Tự biên dịch từ mã nguồn
1. Clone kho mã nguồn:
   ```bash
   git clone https://github.com/your-username/AAMaKer.git
   cd AAMaKer
   ```
2. Build file APK debug hoặc release bằng Gradle wrapper (yêu cầu JDK 17 và Android SDK 35):
   ```bash
   # Linux / macOS
   ./gradlew assembleDebug

   # Windows (PowerShell / CMD)
   .\gradlew.bat assembleDebug
   ```
3. File APK sau khi build sẽ nằm tại `app/build/outputs/apk/debug/`.

---

## 🖥️ Hướng dẫn thiết lập & sử dụng CAR OS

Vào tab **Car OS** trong AAMaKer để thay thế hoàn toàn Google Android Auto bằng nhân CAR OS mã nguồn mở hoặc kết nối thẳng tới Car Stage qua USB/mTLS:

### Bước 1: Chọn chế độ kết nối xe
Mở tab **Car OS** và chọn 1 trong 3 chế độ:
- **Google Android Auto (Chế độ tiêu chuẩn):** Giữ Google Android Auto hoạt động cho Car Stage, AnyAuto và các ứng dụng đã patch.
- **CAR OS (Thay thế hoàn toàn Android Auto):** Thay thế hoàn toàn Android Auto qua cáp USB (AOA) với Launcher, mẫu `CarAppService`, nhạc, thông báo, chia đôi màn hình và thanh điều hướng tự ẩn tối giản.
- **CAR OS Direct Stage (100% Toàn màn hình):** Bỏ qua Launcher của CAR OS và chiếu thẳng Car Stage chia đôi màn hình chiếm 100% màn hình xe với cảm ứng đa điểm gốc.

### Bước 2: Thiết lập chứng chỉ xác thực xe mTLS (Bắt buộc với xe zin)
Màn hình zin theo xe kiểm tra chứng chỉ **Google Automotive Link** trong quá trình bắt tay TLS 1.2:
1. Tại mục **2. Chứng chỉ xác thực xe (mTLS Certificate)**, nhấn **Trích xuất từ AA trên máy** để lấy chứng chỉ trực tiếp từ Google Android Auto đang cài.
2. Hoặc nhấn **Tải chứng chỉ mới nhất** / **Nhập từ APK AA / PEM**.
3. Chờ đến khi trạng thái báo **Đã có chứng chỉ Google Automotive Link hợp lệ**.

### Bước 3: Tránh xung đột USB với Google Android Auto
- Bật **Tự động đóng băng Google AA khi bật CAR OS** (khuyên dùng). AAMaKer sẽ dùng Root, Shizuku hoặc Local ADB tạm tắt `com.google.android.projection.gearhead` để không bị tranh chấp cáp USB.
- Khi chuyển về chế độ **Google Android Auto**, AAMaKer sẽ tự động bật lại.
- Bạn cũng có thể nhấn **Đóng băng Google AA** / **Bật lại Google AA** thủ công bất cứ lúc nào.

### Bước 4: Cấu hình tùy chọn nhanh & quyền hệ thống
- Nhấn **Cấp nhanh quyền CAR OS (Shizuku)** để cấp đầy đủ quyền chạy nền cần thiết.
- Bật **Đưa toàn bộ ứng dụng điện thoại lên CAR OS** để hiển thị mọi app trên máy lên màn hình xe (cần Shizuku, Root hoặc Local Wireless ADB).
- Tùy chọn bật **Cho phép dùng mọi ứng dụng khi xe di chuyển** và **Chia đôi màn hình dùng song song 2 ứng dụng**.
- *(Tùy chọn)* Bật **Kết nối CAR OS Không dây (Bluetooth + Wi-Fi)**:
  1. Cấp quyền Thiết bị lân cận (Bluetooth, Wi-Fi) và Vị trí khi được hỏi.
  2. Chọn **Tương thích giao thức không dây** (`Tự động`, `Màn zin / Tích hợp` hoặc `USB Box / Adapter`).
  3. Ghép đôi Bluetooth điện thoại với xe (hoặc adapter) trong Cài đặt hệ thống, nhấn **Quét lại**, sau đó nhấn **Kết nối** (hoặc **Tự kết nối nền**).
- *(Mẹo: Nhấn **Xem trước giao diện xe** để thử nghiệm ngay trên điện thoại, hoặc nhấn **Mở Cài đặt chi tiết CAR OS** để tùy chỉnh màn hình, thứ tự thanh Dock, giọng nói, âm thanh, OBD2 và Nhà thông minh).*

### Bước 5: Kết nối với xe
- Cắm cáp USB vào cổng Android Auto của xe (kết nối có dây được ưu tiên để ổn định nhất), hoặc kết nối không dây nếu đã bật. Huy hiệu trạng thái phía trên sẽ chuyển sang **Đã kết nối xe**.

---

## 🚗 Sử dụng Android Auto Launcher & Car Stage (Chế độ Google AA)

Nếu bạn giữ nguyên **Google Android Auto** và muốn chạy ứng dụng điện thoại **không cần patch hay nhân bản APK**:
1. **Android Auto All-App Launcher:** Mở tab **Environment**, nhấn **Android Auto All-App Launcher**, tìm và tích các ứng dụng muốn hiển thị, rồi mở **AAMaKer** trên màn hình Android Auto của xe.
2. **Car Stage:** Chuyển sang tab **Car Stage** để cấu hình ứng dụng ghim, bố cục chia đôi màn hình và kết nối qua **Shizuku** hoặc **Local Wireless ADB** (tự tìm mDNS trên Android 11+), sau đó mở **Car Stage** trực tiếp từ Android Auto.

---

## 🔧 Hướng dẫn Patch & Cài đặt ứng dụng

### Bước 1: Chọn ứng dụng hoặc file APK mục tiêu
1. Mở **AAMaKer** và ở tab **Apps**.
2. Chọn mục tiêu từ 1 trong 2 nguồn:
   - **Ứng dụng đã cài:** Duyệt hoặc tìm kiếm trong danh sách app. Dùng bộ lọc **AA Ready** để lọc app đã hỗ trợ Android Auto sẵn, hoặc **System Apps** để hiện thêm app hệ thống. Chạm vào app để chọn.
   - **File ngoài (`APK` / `APKS` / `XAPK` / `APKM`):** Nhấn **Patch File** ở banner trên cùng để chọn gói từ bộ nhớ máy, hoặc nhấn **Install Original** nếu chỉ muốn cài nguyên bản với nguồn Google Play.

### Bước 2: Cấu hình chế độ Patch & tùy chọn
Sau khi chọn app, bạn sẽ được chuyển sang tab **Patch & Install**:

1. **Chọn chế độ Patch (`1. Patch Mode`):**
   - **Parked / Game Mode:** Phù hợp chạy app/game giao diện gốc trên Android 15+ hoặc màn hình tương thích.
   - **Universal AA Wrapper:** Phù hợp chiếu app thường lên màn hình xe qua VirtualDisplay kèm điều khiển cảm ứng.
   - **Dual-Window Mode (Thử nghiệm):** Chạy 2 app song song trên màn hình xe với tỷ lệ tùy chỉnh (50:50 / 60:40 / 70:30), đổi vị trí khung và trộn âm thanh. *(Tốt nhất trên máy đã Root và giữ màn hình điện thoại luôn sáng).*
   - **AnyAuto Companion (Shizuku):** Chiếu app ở 60 FPS mà không sửa APK gốc, giữ nguyên chữ ký gốc, Play Integrity và sinh trắc học.
   - **Unlock Existing AA App:** Mở khóa các app AA bên thứ ba bị Android Auto chặn khi cài ngoài.
   - **Direct Install (No Patch):** Cài file APK đã patch sẵn hoặc app AA gốc với cờ nguồn Google Play Store.
2. **Tùy chỉnh định danh (Tùy chọn):**
   - **Package Name:** Giữ nguyên tên gói gốc (cần gỡ app gốc nếu khác chữ ký) hoặc nhấn **Randomize** để thêm hậu tố mới (ví dụ `.aa123`) cài song song dạng clone.
   - **Car Screen Name:** Đặt tên hiển thị tùy chỉnh trên màn hình xe.
3. **Cấu hình tương thích & khả năng:**
   - Bật/tắt các **Compatibility Options** như *Parked Game Mode*, *Use While Driving*, *Gamepad*, và *Widescreen / Rotate*.
   - Với *Dual-Window Mode* hoặc *Universal AA Wrapper*, cấu hình thêm **Dual-Window Settings** (app phụ, tỷ lệ chia mặc định, trộn âm thanh, tự khởi động) và **Touch Bridge**.
   - Với *Unlock Existing AA App* hoặc *Universal AA Wrapper*, chọn **AA Capabilities** (*Full Screen Projection*, *Car Templates*) và **Launcher Category** (*Navigation*, *IoT*, *Media*, hoặc *POI*).
   - Với *AnyAuto Companion (Shizuku)*, hệ thống tự đóng gói companion app chạy qua server hiển thị quyền Shizuku mà không đụng tới file gốc.

### Bước 3: Chọn phương thức cài đặt & thực thi
1. Tại mục **`2. Install Method (Play Store Spoof)`**, chọn bộ cài đặt:
   - **Shizuku (Khuyên dùng)**
   - **Root (Magisk / KernelSU / APatch)**
   - **LSPosed / Xposed**
   - **Standard Non-Root**
2. Nhấn **Patch & Install** để tự động gộp split, patch manifest/resources, ký APK, lưu một bản tại `/sdcard/Download/AAMaKer/` và cài lên máy.
   - Hoặc nhấn **Patch & Save APK** nếu bạn chỉ muốn xuất file APK đã patch mà chưa cài ngay.
3. Theo dõi tiến trình tại **Console Log** ở cuối màn hình. Hoàn tất xong, kết nối lại điện thoại với xe để thấy ứng dụng xuất hiện trên màn hình!

---

## 🏗️ Kiến trúc dự án

| Module | Mô tả |
| :--- | :--- |
| `:app` | Giao diện Jetpack Compose, `MainViewModel`, kho ứng dụng, hệ thống đa ngôn ngữ 11 thứ tiếng (`AppLocalization`, `CarStageLocalization`, `AareLocalization`), bộ chuyển đổi **Car OS** (`CarConnectionModeManager`, `CarConnectionModeScreen`), Android Auto All-App Launcher (`AnyAutoService`), **Car Stage** (`CarStageCarAppService`, `CarStageTab`, `LocalWirelessAdbClient`, `CarStageSplitCompositor`), và `AAMakerTouchBridgeService` (tiêm cảm ứng qua Accessibility). |
| `:aare-runtime` | Nhân **CAR OS** mã nguồn mở tích hợp sẵn (truyền tải USB AOA có dây & Bluetooth/Wi-Fi không dây, lưu trữ & trích xuất chứng chỉ mTLS, launcher, mẫu `CarAppService`, nhạc Media3, thông báo, dữ liệu xe/OBD2, Nhà thông minh, chia đôi màn hình và xem trước). |
| `:core-aap` | Định nghĩa protobuf Android Auto Protocol (AAP), đóng gói khung dữ liệu, bắt tay TLS 1.2 / mTLS và hỗ trợ khởi tạo không dây cho `:aare-runtime`. |
| `:core-patcher` | Trình patch nhị phân `AndroidManifest.xml` & `resources.arsc`, gộp Split APK / Bundle (`.apks`/`.xapk`), tiêm DEX, engine tạo AnyAuto companion và ký APK V1/V2/V3. |
| `:core-installer` | Bộ cài đặt đa chế độ hỗ trợ Shizuku (`UID 2000`), Root (`libsu`), Local Wireless ADB, kiểm tra trạng thái LSPosed và `PackageInstaller` Session tiêu chuẩn. |
| `:aa-stub-runtime` | Runtime stub gọn nhẹ (`AAMakerCarAppService`) và compositor chia đôi màn hình được tiêm vào APK đích cho Universal AA Wrapper. |
| `:anyauto-runtime` | Mẫu runtime companion chuyên dụng sử dụng VirtualDisplay quyền Shizuku, touch bridge và thanh điều hướng nổi. |
| `:xposed-hook` | Module LSPosed/Xposed hai API hỗ trợ **Modern Xposed API (`libxposed` API 101/102)** qua `GearheadModernXposedHook` và API cũ 82/93 qua `GearheadXposedHook` để giả lập nguồn cài đặt, bỏ qua cảm biến lái xe và tích hợp `LsposedBridge`. |

---

## ⚠️ Tuyên bố miễn trừ trách nhiệm

Dự án này chỉ phục vụ mục đích học tập và tùy biến cá nhân. **Mọi tính năng xem video và phát đa phương tiện đều chỉ mang tính thử nghiệm và không được khuyến khích sử dụng khi đang lái xe.** Việc sử dụng ứng dụng chưa tối ưu, xem video hoặc chơi game khi điều khiển phương tiện giao thông là nguy hiểm và có thể vi phạm pháp luật tại nơi bạn sinh sống. Hãy luôn tập trung lái xe an toàn và chỉ sử dụng các tính năng này khi xe đã đỗ.
