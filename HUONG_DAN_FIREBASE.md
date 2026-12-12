# Hướng dẫn bật Firebase cho tính năng Bạn bè đa thiết bị

Ứng dụng **Hôm Nay Ăn Gì?** hỗ trợ **tự động phát hiện cấu hình Firebase**:
- **Chưa có `app/google-services.json`**: App vẫn build và chạy bình thường ở chế độ cục bộ (Room SQLite), hoàn toàn không bị lỗi hay văng app.
- **Đã có `app/google-services.json`**: Tự động bật đồng bộ thời gian thực (**Cloud Firestore**) cho toàn bộ cụm **Bạn bè**:
  - Tìm và gửi lời mời kết bạn theo ID giữa **2 điện thoại khác nhau**.
  - Chấp nhận / từ chối lời mời, thu hồi lời mời đã gửi, hủy kết bạn hai chiều theo thời gian thực.
  - Chia sẻ món ăn + lịch sử chia sẻ 2 chiều & hộp thư nhận ngay trên máy kia.
  - Tạo nhóm ăn trưa, bỏ phiếu nhảy số thời gian thực, chốt món & chia tiền, xóa cuộc bình chọn.

---

## Các bước cài đặt (khoảng 5 phút, miễn phí hoàn toàn)

### Bước 1: Tạo dự án Firebase và thêm ứng dụng Android
1. Mở [Firebase Console](https://console.firebase.google.com/) → nhấn **Create a project** (tạo dự án mới, có thể tắt Google Analytics cho nhanh).
2. Trong dự án vừa tạo, chọn biểu tượng **Android** để thêm app:
   - **Android package name**: nhập đúng `vn.homnayangi.app`
   - **App nickname**: `HomNayAnGi`
3. Tải tệp **`google-services.json`** và chép vào đúng đường dẫn:
   ```text
   d:\HomNayAnGi_MVVM\app\google-services.json
   ```

### Bước 2: Bật Cloud Firestore
1. Trong menu bên trái Firebase Console → chọn **Build → Firestore Database** → nhấn **Create database**.
2. Chọn khu vực gần Việt Nam (ví dụ `asia-southeast1` - Singapore).
3. Chọn **Start in test mode** (hoặc dùng bộ Rules bảo mật bên dưới).

### Bước 3: Bật Anonymous Authentication (khuyến nghị) & đặt Rules
1. Vào **Build → Authentication → Sign-in method** → bật **Anonymous** (để ứng dụng tự xác thực phiên ẩn danh khi truy cập Firestore).
2. Vào **Firestore Database → Rules** và dán bộ quy tắc sau rồi nhấn **Publish**:

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    // Khuyến nghị: đã bật Anonymous Auth thì dùng request.auth != null
    // Nếu chưa bật Anonymous Auth để test nhanh trong môn học, thay dòng dưới bằng: allow read, write: if true;
    match /users/{userId} {
      allow read, write: if request.auth != null;
    }
    match /friendships/{pairId} {
      allow read, write: if request.auth != null;
    }
    match /shares/{shareId} {
      allow read, write: if request.auth != null;
    }
    match /polls/{pollId} {
      allow read, write: if request.auth != null;
    }
  }
}
```

### Bước 4: Gradle Sync và chạy thử trên 2 máy
1. Trong Android Studio, nhấn **Sync Project with Gradle Files** (Gradle sẽ tự nhận `app/google-services.json` và kích hoạt plugin `google-services`).
2. Cài app lên 2 điện thoại (hoặc 2 máy ảo):
   - **Máy A**: Đăng ký tài khoản mới → vào tab **Bạn bè**, thấy dòng xanh **● Đã đồng bộ Firebase · Kết nối đa thiết bị trực tuyến** → sao chép mã ID (dạng `u_xxxxxxxx`).
   - **Máy B**: Đăng ký tài khoản khác → vào tab **Bạn bè → dấu + → Thêm bạn bằng ID** → nhập ID của Máy A → bấm **Gửi lời mời**.
   - **Máy A**: Tab **Lời mời** lập tức hiện lời mời của Máy B → bấm **Chấp nhận** → cả hai máy đều thấy nhau trong danh sách bạn bè và có thể **Gửi món** / **Bình chọn nhóm ăn trưa** theo thời gian thực!
