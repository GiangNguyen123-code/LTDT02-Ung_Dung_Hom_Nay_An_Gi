# Hôm Nay Ăn Gì? — MVVM 2.2

Ứng dụng Android Kotlin, XML và ViewBinding. Tên project **HomNayAnGi_MVVM**, tên ứng dụng **Hôm Nay Ăn Gì?**, package/applicationId **vn.homnayangi.app**. Không sử dụng tên studentmanagement trong ảnh mẫu.

## Mở và chạy

1. Giải nén ZIP, mở thư mục `HomNayAnGi_MVVM` chứa `settings.gradle` bằng Android Studio.
2. Chọn Gradle JDK 17 hoặc JDK đi kèm Android Studio; cài Android SDK Platform 35 nếu được hỏi.
3. Chờ Gradle Sync, chọn cấu hình **app**, chạy trên điện thoại/máy ảo từ Android 8.0 (API 26).
4. Cho phép Internet để tải thư viện lần đầu. Không cần khóa Google để đăng nhập, quay món, kết bạn cục bộ, chia sẻ và xem thời tiết.

Lệnh Windows từ thư mục project:

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
```

## Cấu trúc MVVM

Các thư mục dưới đây nằm trong `app/src/main/java/vn/homnayangi/app/`.

| Thư mục/tệp | Nhiệm vụ |
| --- | --- |
| `model/` | Món ăn, tài khoản, bạn bè, chia sẻ, lượt quay, dự báo, bộ lọc và các bản chụp chỉ đọc cho UI. |
| `data/` | `BoLuuDuLieu` dùng Room Database (`data/room/CoSoDuLieuAnGi`, 12 bảng SQLite) kèm tự động di chuyển dữ liệu cũ từ SharedPreferences; `DuLieuMau` cung cấp dữ liệu lần đầu; `KhoAnhMon` quản lý ảnh. |
| `network/` | `NguonDuBao` gọi Open-Meteo; `NguonQuanGan` gọi Google Places; `NguonQuanMo` gọi Overpass; `KetNoiGemini`, `NguonQuanAI`, `NguonChatAI` gọi Gemini API; `NguonBanBeFirebase` đồng bộ Bạn bè/Chia sẻ/Bình chọn qua Cloud Firestore. |
| `repository/` | `KhoUngDung` xử lý tài khoản, kết bạn, chia sẻ và lưu dữ liệu; `KhoBanBeCloud` điều phối Firebase realtime + Room cục bộ; `KhoDiaDiem` truy cập dữ liệu thời tiết/quán ăn; `KhoChatAI` kết nối Gemini AI kèm dự phòng ngoại tuyến; `GoiYMon` lọc/gợi ý/quay món. |
| `viewmodel/ChinhViewModel.kt` | Cung cấp LiveData chỉ đọc và nhận thao tác từ UI; giữ bộ lọc, chế độ quay, tab và bản nhập qua thay đổi cấu hình. |
| `viewmodel/ThoiTietViewModel.kt` | Tải dự báo bằng coroutine trong `viewModelScope`, giữ trạng thái tải/lỗi/kết quả. |
| `viewmodel/TimQuanViewModel.kt` | Quản lý tìm quán, hủy lượt tìm cũ, công bố trạng thái cho UI. |
| `viewmodel/ChatViewModel.kt` | Quản lý hội thoại trợ lý Măm Măm, gọi Gemini AI bất đồng bộ và rơi về gợi ý cục bộ khi ngoại tuyến. |
| `viewmodel/BanBeViewModel.kt` | Quản lý đồng bộ Firebase Firestore realtime (bạn bè, lời mời đến/đi, hủy kết bạn, chia sẻ món, bình chọn nhóm). |
| `viewmodel/NhaMayViewModel.kt` | Tạo ViewModel và truyền repository. |
| `ui/` | Fragment, adapter và các màn hình; quan sát trạng thái, gắn ViewBinding, nhận thao tác. `ViTriThietBi` xử lý quyền và vị trí gắn với Activity. |
| `ManHinhChinh.kt` | Khởi tạo giao diện, điều hướng, mở ứng dụng ngoài và các thao tác Android. |
| `UngDungAnGi.kt` | Khởi tạo các phụ thuộc dùng chung trong ứng dụng. |

Luồng xử lý: **UI → ViewModel → Repository → nguồn lưu/mạng**. Kết quả quay về **LiveData → UI**. ViewModel không giữ Activity/View/Context. UI không tự gọi API thời tiết/Places hoặc sửa dữ liệu lưu trực tiếp. Danh mục quan sát state bằng `viewLifecycleOwner`; các khung thời tiết/tìm quán bỏ observer khi tháo view.

Tên lớp, hàm, biến tự viết dùng tiếng Việt không dấu: `ketBanBangId`, `lichSuChiaSeVoiBan`, `yeuCauQuyenViTri`, `timQuanGanDay`, `taiDuBao`, `nguoiNhan`… Các hàm override Android như `onCreate`, `onResume`, `onBindViewHolder` giữ tên API bắt buộc. Tên lớp framework, thuộc tính ViewBinding sinh từ XML và tên trường JSON của phiên bản trước được giữ theo hợp đồng tương ứng.

## ID tài khoản và kết bạn

- **Cá nhân → Mở hồ sơ → ID tài khoản**: xem/sao chép ID. ID cũng xuất hiện ở đầu tab **Bạn bè** và màn quản trị tài khoản.
- ID tài khoản mới được sinh riêng, lưu cố định cùng tài khoản. Đổi tên hiển thị không đổi ID.
- **Bạn bè → dấu + → Thêm bạn bằng ID**: nhập ID của người cần kết bạn. Không nhập email ở tính năng này. Email vẫn dùng cho đăng nhập/khôi phục mật khẩu.
- Người nhận đăng nhập tài khoản của họ, mở **Bạn bè → Lời mời → Chấp nhận**. Sau đó cả hai đều có người kia trong danh sách.
- Chặn tự kết bạn, ID không tồn tại/bị khóa, hai người đã kết bạn, lời mời trùng và lời mời ngược chiều đang chờ.
- Có thể tìm bạn bằng tên hoặc ID.

**Phạm vi dữ liệu & Đồng bộ đa thiết bị (Firebase):** ứng dụng hỗ trợ cả hai chế độ tự động:
- Khi đã thêm `app/google-services.json` (xem hướng dẫn chi tiết tại `HUONG_DAN_FIREBASE.md`), cụm **Bạn bè** (tìm bạn bằng ID, lời mời đến/đã gửi, hủy lời mời, hủy kết bạn, chia sẻ món, lịch sử 2 chiều và bình chọn nhóm ăn trưa) tự động đồng bộ **thời gian thực qua Cloud Firestore** giữa nhiều điện thoại khác nhau.
- Khi chưa có `app/google-services.json`, app tự động chạy an toàn ở chế độ cục bộ (Room SQLite) trên cùng một thiết bị mà không bị lỗi.

## Lịch sử chia sẻ theo từng người bạn

1. Quay món, ở **Kết quả gacha** nhấn biểu tượng **Chia sẻ**.
2. Chọn người nhận và nhập lời nhắn rồi gửi.
3. Mở **Bạn bè**, nhấn vào tên/thẻ của người đó để xem **Lịch sử chia sẻ món**.
4. Lịch sử gồm cả món bạn gửi lẫn món bạn nhận từ người này, mới nhất ở đầu. Mỗi mục có hướng gửi/nhận, ngày, tên món và lời nhắn; mục được chia sẻ từ kết quả quay có nhãn **Sau khi quay**.
5. Nhấn **Xem món** để mở chi tiết; nút **Gửi món** trên thẻ bạn bè mở danh sách món có ảnh, giá và ô tìm theo tên hoặc loại món. Món vừa quay nằm đầu danh sách. Chạm thẻ món để mở màn hình viết lời nhắn.

Danh sách chỉ gồm các bài chia sẻ mà tài khoản hiện tại là người gửi hoặc người nhận trong cuộc trao đổi với người bạn đã chọn. Không hiển thị lịch sử quay riêng tư/chưa chia sẻ của người khác.

Bài chia sẻ mới lưu ID người nhận và có thể lưu ID lượt quay nguồn. Khi mở bản này lần đầu, dữ liệu chia sẻ cũ lưu email được chuyển sang ID theo tài khoản tương ứng; giữ nguyên mã bài, món, lời nhắn và thời điểm. Giữ nguyên applicationId và khóa lưu cũ để hỗ trợ đọc dữ liệu đã có, nếu bản cập nhật được ký cùng khóa ký với bản đang cài.

## Màn hình mở app và phiên đăng nhập

Mỗi lần mở ứng dụng mới (Activity mới, không phải xoay màn hình), ứng dụng kết thúc phiên đăng nhập cũ và hiện lại màn hình chào gốc có logo, giới thiệu và nút **Bắt đầu ngay**. Sau đó vào Trang chủ ở chế độ khách. Tài khoản, ID, bạn bè và lịch sử vẫn được giữ; bạn tự đăng nhập khi cần dùng tính năng thành viên. Nhấn **Đăng xuất** cũng quay về màn hình chào. Đăng nhập và vị trí không bị xóa chỉ vì app tạm chuyển sang hộp quyền, Cài đặt hoặc Google Maps.

## Quyền vị trí và danh sách quán trong app

- Nhấn **Tìm quán gần đây** ở Chi tiết món hoặc Kết quả gacha → cấp quyền vị trí → vào trang tìm quán và tự tải danh sách ngay trong app.
- Hiển thị **tối đa 3 quán gần nhất trong bán kính 5 km**, sắp xếp khoảng cách đường thẳng tăng dần. Nếu nguồn chỉ có 1–2 quán thì hiển thị đúng số đó; không chèn quán mẫu hoặc quán ngoài 5 km để đủ 3.
- Không cần mở Google Maps để xem tên quán. Nhấn tên/thẻ một quán mới mở chỉ đường Google Maps tới tọa độ quán đó.
- Khi chưa cấu hình khóa Google, ứng dụng lấy dữ liệu quán thật từ **OpenStreetMap qua Overpass**, có ghi nguồn ngay bên dưới kết quả. Không cần API key. Nguồn cộng đồng có thể thiếu quán, địa chỉ, giờ mở cửa hoặc tạm quá tải; không có điểm sao Google thì không tự tạo điểm sao.
- Khi có khóa Google Places hợp lệ, ưu tiên Places; nếu dịch vụ lỗi hoặc không có kết quả thì thử nguồn dữ liệu mở. Bản đồ nhúng vẫn là phần tùy chọn khi có Maps key/Play services.
- Ứng dụng dò tên quán, tên khác và loại món do OpenStreetMap ghi nhận. Nếu tên món đầy đủ không khớp, ứng dụng thử cụm ngắn hơn hoặc gợi ý các quán ăn gần đó. Kết quả gợi ý có ghi chú cần xác nhận thực đơn với quán. Để trống ô tìm kiếm để xem các quán gần nhất.
- Khi nguồn Overpass lỗi, trả rỗng hoặc không đọc được phản hồi, ứng dụng thử máy chủ tiếp theo. Ứng dụng có sẵn dữ liệu OpenStreetMap đã tải cho khu vực trung tâm Đà Nẵng, có ghi ngày dữ liệu và chỉ hiện các địa điểm nằm trong 5 km từ vị trí thiết bị. Các khu vực khác cần nguồn trực tuyến hoạt động. Kết quả OSM được giữ trong bộ nhớ 5 phút nếu vị trí thay đổi dưới 50 m, để giảm tải và tra cứu lại nhanh. Mỗi kết quả vẫn được lọc lại theo bán kính 5 km từ vị trí mới.
- Hỗ trợ quyền vị trí gần đúng/chính xác, chỉ dùng khi đang mở tính năng. Từ chối/chặn quyền có hướng dẫn xin lại/mở Cài đặt; GPS tắt có lựa chọn bật vị trí và tự thử lại khi quay về app; quá thời gian lấy tọa độ có nút thử lại.
- Cần Internet và quyền Vị trí. Tọa độ được gửi tới nguồn tra cứu địa điểm khi người dùng yêu cầu tìm quán; thời tiết vẫn dùng Open-Meteo. Dữ liệu tài khoản/bạn bè tiếp tục lưu cục bộ.

Nguồn: [OpenStreetMap](https://www.openstreetmap.org/copyright), [Overpass API](https://wiki.openstreetmap.org/wiki/Overpass_API).

## Animation quay món

Dải quay dùng một Canvas, chỉ vẽ các thẻ đang nhìn thấy. Ảnh thu nhỏ được giải mã ngoài luồng UI và dùng lại cho các thẻ trùng món. Vị trí chuyển động dạng số thực để không bị nhảy từng pixel ở đoạn chậm; đường cong tăng/giảm tốc mượt, khoảng 3,4 giây và dừng đúng tâm món trúng, có nhấn nhẹ món được chọn. **Bỏ qua hiệu ứng** vẫn lưu đúng một lượt quay. Nếu Android tắt animation, bỏ qua hiệu ứng tự động. Khi đóng màn hình, tác vụ tải ảnh/animation được hủy.

## Thời tiết

- Ở thẻ thời tiết Trang chủ, nhấn **Dùng vị trí**; khi mở trang **Món hợp thời tiết** lần đầu, ứng dụng cũng bắt đầu yêu cầu quyền vị trí.
- Được cấp quyền: lấy vị trí rồi tải thời tiết hiện tại và dự báo các ngày từ Open-Meteo. Không cần API key.
- Có thể chọn ngày để đổi danh sách món phù hợp; **Cập nhật thời tiết** lấy lại dự báo theo vị trí.
- Khi từ chối quyền hoặc lỗi mạng, hiện thông báo và nút thử lại. Không tự lặp yêu cầu cấp quyền liên tục.

## Cấu hình Google Maps/Places và Gemini AI (tùy chọn)

- Bật **Places API (New)** và **Maps SDK for Android** trong Google Cloud project có billing khi cần dữ liệu Places và bản đồ nhúng.
- Tạo khóa **Gemini API** từ Google AI Studio để bật trợ lý chat **Măm Măm AI** hội thoại tự nhiên và gợi ý quán theo khu vực (khi chưa có khóa hoặc mất mạng, chat Măm Măm tự động rơi về bộ gợi ý ngoại tuyến).

Đặt các khóa trong `local.properties` ở thư mục project:

```properties
PLACES_API_KEY=KHOA_PLACES_CUA_BAN
MAPS_API_KEY=KHOA_MAPS_CUA_BAN
GEMINI_API_KEY=KHOA_GEMINI_CUA_BAN
```

Giữ nguyên dòng `sdk.dir` do Android Studio tạo. Có mẫu `local.properties.example`. Không đưa khóa cá nhân lên Git.

Giới hạn khóa cho package `vn.homnayangi.app`, SHA-1 của bản cài và các API tương ứng. Lấy SHA-1 bằng `.\gradlew.bat :app:signingReport`, sau đó Sync/Run lại. Bản đồ nhúng cần Google Play services/máy ảo Google APIs.

Tài liệu chính thức: [Places SDK](https://developers.google.com/maps/documentation/places/android-sdk/config), [Maps SDK](https://developers.google.com/maps/documentation/android-sdk/get-api-key), [Android ViewModel](https://developer.android.com/topic/libraries/architecture/viewmodel), [quyền vị trí](https://developer.android.com/develop/sensors-and-location/location/permissions).

## Tài khoản thử

| Tài khoản | ID | Email | Mật khẩu |
| --- | --- | --- | --- |
| Người dùng | `nguyen_an` | `an.nguyen@email.com` | `An123456` |
| Bạn bè mẫu | `minh_anh` | `minh.anh@email.com` | `BanBe123!` |
| Quản trị | Phiên quản trị riêng | `admin@angi.vn` | `Admin123!` |

Các bạn bè mẫu đã có một số kết nối minh họa. Để thử gửi lời mời mới từ đầu: đăng ký tài khoản mới, sao chép ID; đăng nhập tài khoản khác, gửi lời mời bằng ID vừa sao chép; quay lại tài khoản mới để chấp nhận.

## Kiểm thử đi kèm

`app/src/test/java/vn/homnayangi/app/` gồm 44 kiểm thử nghiệp vụ: kết bạn hai chiều, chặn email/ID sai/tự kết bạn/trùng/ngược chiều, lời mời đã gửi/hủy lời mời, hủy kết bạn, xóa cuộc bình chọn, đồng bộ Firebase Firestore (parse document, mã cặp bạn, merge cloud), chia sẻ sau quay, lịch sử hai chiều, bảo vệ lịch sử khỏi tài khoản thứ ba, nâng cấp dữ liệu cũ, chặn chia sẻ không hợp lệ, phiên mở app mới, đọc nguồn quán, bộ lọc 5 km, xóa món riêng của thành viên, đổi mật khẩu, xóa/đổi tên danh mục và nhãn an toàn, quản trị xóa đánh giá công khai, ghi nhớ phiên quản trị, chuyển đổi bản nhập món, đọc phản hồi Gemini AI cho khung chat Măm Măm và kiểm thử chuyển đổi 12 bảng Room Database / TypeConverter.

Các thao tác quyền Android, GPS, bản đồ và thời tiết qua mạng cần kiểm tra thêm trên thiết bị thật/máy ảo với các trạng thái quyền tương ứng. Xem `KIEM_TRA_THU_CONG.md`.

Nguồn ảnh và giấy phép ở `licenses/FOOD_PHOTOS.md`; giấy phép phông chữ ở `licenses/`.
