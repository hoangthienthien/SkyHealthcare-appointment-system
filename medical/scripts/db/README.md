# Database cho Phase 1

Các file này chỉ bổ sung nghiệp vụ. V1-V7 và mã Java Auth được giữ nguyên.
Không có lệnh DROP DATABASE, DELETE hay TRUNCATE trong quy trình chuẩn bị dữ liệu.

## Chạy một lần trên database hiện tại

Thực hiện từ thư mục gốc dự án, với Docker PostgreSQL đang chạy.

1. Khởi động ứng dụng để Flyway tự áp dụng V8-V11:

   ```powershell
   .\gradlew.bat bootRun
   ```

   Chờ thông báo ứng dụng khởi động thành công rồi dừng bằng Ctrl+C. Giữ nguyên
   Docker PostgreSQL. Nếu ứng dụng đang được chạy bằng IDE, build và khởi động
   lại từ IDE cũng được. Không sửa Flyway history, không dùng `repair`, không tạo
   lại database. Nếu đang trỏ đến database khác, kiểm tra lại datasource trước.

2. Chạy seed; script tự kiểm chứng trước khi commit:

   ```powershell
   powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\db\Seed-Phase1.ps1
   ```

   Mặc định: container `medical_postgres_container`, database `medical_db`, user
   `admin`, đúng docker-compose hiện tại. Các tham số này có thể đổi bằng
   `-Container`, `-Database`, `-DbUser`. Kết nối dùng PostgreSQL bên trong container;
   không cần cài psql trên Windows. Không chạy workload ghi dữ liệu trong lúc seed.

   Mốc dữ liệu mặc định là ngày chạy theo `Asia/Bangkok`. Muốn tái lập cùng mốc:

   ```powershell
   powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\db\Seed-Phase1.ps1 -AnchorDate 2026-10-31
   ```

   Chọn mốc gần ngày chạy để dataset còn có cả quá khứ và tương lai. Mốc đã chọn
   được suy ra từ slot concurrency, không thay đổi khi chạy lại.

3. Kiểm tra độc lập và thử các ràng buộc:

   ```powershell
   powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\db\Seed-Phase1.ps1 -VerifyOnly
   powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\db\Seed-Phase1.ps1 -TestConstraints
   ```

   `-VerifyOnly` chỉ chạy SQL kiểm tra. `-TestConstraints` thử 10 trường hợp sai
   và rollback; sequence có thể tăng dù bản ghi không được lưu. Script trả lỗi
   nếu có bất kỳ kiểm tra nào không đạt. Chạy lại seed trên snapshot nguyên vẹn
   sẽ kiểm tra và bỏ qua chèn dữ liệu, không tạo thêm bản ghi.

4. Khởi động lại ứng dụng để bắt đầu code và thử API Phase 1.

Nếu dùng psql trực tiếp, chạy `seed_phase1.sql` với `-X -v ON_ERROR_STOP=1 -f`;
giữ `verify_phase1.sql` cùng thư mục vì seed dùng `\ir` để kiểm tra trong cùng
transaction. Có thể truyền mốc bằng `-v anchor_date=2026-10-31`.

## Dataset sau khi seed

| Bảng | Bản ghi |
|---|---:|
| specialties | 6 |
| patients | 200.000 |
| doctors | 50 |
| time_slot | 50.001 |
| appointments | 1.000.000 |
| medical_records | 700.000 |
| prescription_items | 1.400.000 |

Trong đó có 50.000 slot thường và một slot dành riêng cho concurrency. Có 400
ngày quá khứ, 100 ngày tương lai, 50 bác sĩ, mỗi ngày hai ca. Không seed ca vào
ngày mốc để tránh ca đã trôi qua một phần khi đang chạy script.

Các trạng thái appointment: 700.000 COMPLETED, 100.000 CANCELLED, 50.000 NO_SHOW,
50.000 PENDING, 100.000 CONFIRMED. Chỉ COMPLETED có bệnh án, mỗi bệnh án có hai
dòng thuốc. Dữ liệu y tế/thuốc hoàn toàn giả lập cho benchmark.

Mười bác sĩ đầu có tải cao hơn các bác sĩ còn lại. Capacity dao động 20-30;
có slot đầy và slot còn chỗ. Patient được luân phiên có tính xác định để không
có hai lịch chưa hủy trong cùng ca, kể cả khác bác sĩ. Pediatrics dùng nhóm
40.000 trẻ em; các chuyên khoa còn lại dùng nhóm 160.000 người lớn.

`booked_count` đếm tất cả trạng thái trừ CANCELLED; tổng ban đầu là 900.000.
COMPLETED và NO_SHOW vẫn giữ số chỗ đã đặt trong ca quá khứ, nhưng ca quá khứ
có status CLOSED. OPEN không đồng nghĩa còn chỗ: API cần kiểm tra thêm
`booked_count < max_capacity`.

## Tài khoản Auth

Tài khoản, password hash, role/permission và refresh token hiện có được kiểm tra
giữ nguyên trước khi commit. Tái sử dụng `patient` và `doctor` cho hồ sơ đầu tiên.
Tạo thêm 199.999 tài khoản patient và 49 tài khoản doctor, với đúng role tương ứng.
Với database hiện tại có ba account, tổng users sau seed là 200.051.

Tài khoản benchmark mẫu, có thể dùng cho Postman:

```json
{
  "username": "p1_patient_000002",
  "password": "Phase1Bench!2026"
}
```

Doctor mẫu: `p1_doctor_002`, cùng password. Password này chỉ áp dụng cho tài khoản
benchmark mới, không phải password của `admin`, `patient`, `doctor` cũ. Các email
giả dùng miền `phase1-benchmark.invalid`. Script tính BCrypt một lần từ trước,
không chạy 200.000 lần BCrypt trong PostgreSQL.

SQL xác minh username, gán role, các permission quan trọng và liên kết Auth. Để
xác nhận luồng ứng dụng sau khi đã khởi động lại, chạy:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\db\Test-Phase1Auth.ps1
```

Script thử login, JWT subject/authorities, refresh-token, logout và xác nhận token
đã bị thu hồi với cả patient/doctor benchmark. Đổi URL bằng `-BaseUrl` nếu cần.
Các Auth integration test hiện có vẫn giữ nguyên.

## Slot concurrency cho Phase 3

```sql
SELECT id, code, doctor_id, starts_at, max_capacity, booked_count, status, version
FROM time_slot
WHERE code = 'P3-CONCURRENCY-10';
```

Slot nằm ở ngày mốc +101, capacity 10, booked_count 0, status OPEN, version 0,
không có appointment. Khi test 100 request, dùng 100 patient khác nhau để đo
tranh chấp sức chứa; dùng cùng một patient sẽ chủ yếu kiểm tra unique booking.
Kết quả đúng: 10 lượt thành công, 90 lượt bị từ chối, booked_count bằng 10.

Không có trigger tự cập nhật counter hoặc khóa booking. Khi triển khai Phase 3,
API phải cập nhật appointment và counter trong cùng transaction, đồng thời dùng
chiến lược khóa/atomic update phù hợp. CHECK chỉ bảo vệ khoảng [0, capacity]; nó
không đảm bảo counter bằng tổng appointment và không tự ngăn race condition.
Map `time_slot.version` vào `@Version` khi thực hành optimistic locking.

## Ranh giới schema và kiểm chứng

- Slot là ca AM 08:00-12:00 hoặc PM 13:00-17:00 theo Asia/Bangkok. CHECK buộc
  giờ theo ca; UNIQUE(doctor_id, slot_date, session) ngăn trùng ca bác sĩ.
- UNIQUE có điều kiện ngăn hai appointment chưa hủy của cùng patient/slot. Đặt
  lại sau hủy được phép. Kiểm tra patient trùng ca ở bác sĩ khác, role phù hợp và
  bệnh án chỉ thuộc lịch COMPLETED được thực hiện bằng SQL kiểm chứng của dataset;
  API tương lai cần giữ các quy tắc này khi ghi dữ liệu.
- Các FK dùng RESTRICT để tránh xóa mất lịch sử khám. PK dùng BIGINT IDENTITY,
  thời điểm dùng TIMESTAMPTZ, tiền dùng NUMERIC(12,2), trạng thái dùng VARCHAR + CHECK.
- Không có index tối ưu query mới. Chỉ có PK/UNIQUE và partial UNIQUE phục vụ
  tính đúng đắn, gồm một số UNIQUE nhiều cột. Bốn index phụ Auth cũ được giữ nguyên.
- ANALYZE cập nhật thống kê sau seed; không tạo index. So sánh Phase 1/2 trên cùng
  dữ liệu, cùng thống kê phù hợp, cùng query và cùng quy trình warm-up.
- Verify là kiểm tra snapshot ban đầu: sau khi API/load test tạo/hủy lịch, số lượng,
  counter hoặc version thay đổi có chủ đích có thể khiến verify báo lỗi. Script
  không tự reset dữ liệu. Muốn benchmark lặp lại, tạo một database thử nghiệm riêng
  từ snapshot đã seed theo lựa chọn của bạn; không dùng seed để xóa dữ liệu hiện tại.
  Kiểm tra `unexpected_performance_indexes` cũng sẽ báo lỗi có chủ đích sau khi
  bạn bổ sung index tối ưu ở Phase 2; lúc đó đánh giá riêng kết quả kiểm tra này.
- Nếu bảng nghiệp vụ đã có dữ liệu nhưng không có marker dataset, seed sẽ dừng.
  Nếu seed lỗi, transaction rollback cả users mới và dữ liệu nghiệp vụ. Sequence
  có thể có khoảng trống; script luôn tìm FK theo mã, không giả định id liên tục.
- Seed cần thời gian, dung lượng dữ liệu/index/WAL và transaction đủ lớn. Không
  tắt FK, trigger, WAL hoặc durability để tăng tốc. Thời gian thực tế phụ thuộc máy.
