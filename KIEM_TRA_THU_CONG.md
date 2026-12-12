# Kiểm tra thao tác trên Android — bản 2.2

| Thao tác | Kết quả cần thấy |
| --- | --- |
| Đóng app rồi mở mới, kể cả bản cũ từng đăng nhập | Màn hình chào gốc hiện lại; Bắt đầu vào Trang chủ ở chế độ khách. |
| Đăng nhập → xoay màn hình | Giữ màn hình/phiên hiện tại, không bị đăng xuất vì xoay máy. |
| Đăng xuất trong hồ sơ | Quay về màn hình chào; tài khoản, ID và lịch sử cũ vẫn còn khi đăng nhập lại. |
| Đăng ký → mở hồ sơ → sao chép ID | ID riêng, sao chép được; đổi tên không đổi ID. |
| Hai tài khoản A/B: A gửi ID B → B chấp nhận | Hai tài khoản xuất hiện trong danh sách bạn bè của nhau. |
| Bạn bè → Gửi món hoặc Lịch sử chia sẻ → Gửi món | Bảng có ảnh, giá, ô tìm và món vừa quay ở đầu. Chọn món sẽ mở màn hình gửi cho đúng người bạn. |
| A quay món → chia sẻ B → nhấn thẻ B | Thấy món đã gửi; đổi sang B thì thấy hướng đã nhận. |
| Chưa có quyền → Tìm quán từ Chi tiết/Kết quả quay | Xin quyền Android rồi vào trang tìm quán và tải danh sách trong app. |
| Có mạng/vị trí, không có khóa Google | Hiện tối đa 3 quán thật trong bán kính 5 km từ nguồn mở, gần nhất trước. |
| Nguồn chỉ có 1–2 quán trong 5 km | Hiện đúng 1–2 quán, không lấy quán ngoài bán kính để đủ 3. |
| Bấm tên/thẻ một quán | Mở Google Maps/trình duyệt với chỉ đường tới quán đó. Không mở Maps chỉ vì vừa cấp vị trí. |
| Không có quán khớp tên món | Hiện quán ăn gần nhất cùng thông báo cần hỏi quán về món. |
| Từ chối/chặn quyền hoặc tắt GPS | Có hướng dẫn cấp lại quyền/bật vị trí, nút thử lại dùng được. |
| Trang chủ → Dùng vị trí ở thời tiết | Xin quyền nếu cần rồi tải dự báo. |
| Tắt mạng hoặc nguồn quán quá tải | Ở gần vùng dữ liệu Đà Nẵng, hiện các quán đã tải trong 5 km kèm ngày dữ liệu. Ngoài vùng này, hiện lỗi và nút thử lại. |
| Xóa từ khóa rồi nhấn Tìm quán | Danh sách quán gần vị trí hiện tại được sắp theo khoảng cách. |
| Nhấn Quay món | Chuẩn bị ảnh ngắn, chuyển động tăng/giảm tốc, dừng đúng tâm món và mở kết quả. |
| Bỏ qua hiệu ứng hoặc tắt animation Android | Vẫn mở đúng món, lịch sử chỉ có một lượt quay. |
| Đóng hộp quay/ra khỏi Activity trong lúc tải | Hủy tác vụ/animation, không tự mở kết quả sau khi đã đóng. |
