package net.codejava.medical.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/*
- Mỗi phần tử trong Enum thực chất là một biến: public static final ErrorCode => bản chất là đối tượng nên nó sẽ mang
bên mình các thuộc tính (3 thuộc tính)
*/
@Getter // giúp tự động sinh ra 3 hàm getCode(), getMessage(), getHttpStatus() tại thời điểm biên dịch
public enum ErrorCode {
    // ===== THÀNH CÔNG =====
    SUCCESS(1000, "Thành công", HttpStatus.OK),
    // ===== LỖI XÁC THỰC — Authentication (9xxx) =====
    JWT_EXPIRED(9001, "Token đã hết hạn. Vui lòng đăng nhập lại.", HttpStatus.UNAUTHORIZED),
    JWT_INVALID_SIGNATURE(9002, "Token không hợp lệ. Chữ ký bị giả mạo.", HttpStatus.UNAUTHORIZED),
    JWT_MALFORMED(9003, "Token không đúng định dạng.", HttpStatus.UNAUTHORIZED),
    UNAUTHENTICATED(9010, "Bạn chưa đăng nhập. Vui lòng gửi token hợp lệ.", HttpStatus.UNAUTHORIZED),
    BAD_CREDENTIALS(9011, "Sai tên đăng nhập hoặc mật khẩu.", HttpStatus.UNAUTHORIZED),
    ACCOUNT_DISABLED(9012, "Tài khoản đã bị vô hiệu hóa.", HttpStatus.FORBIDDEN),
    // ===== LỖI PHÂN QUYỀN — Authorization (90xx) =====
    ACCESS_DENIED(9020, "Bạn không có quyền truy cập tài nguyên này.", HttpStatus.FORBIDDEN),
    // ===== LỖI NGHIỆP VỤ — Business (1xxx) =====
    USER_NOT_FOUND(1001, "Không tìm thấy người dùng.", HttpStatus.NOT_FOUND),
    ROLE_NOT_FOUND(1003, "Không tìm thấy vai trò.", HttpStatus.NOT_FOUND),
    DUPLICATE_USERNAME(1004, "Tên đăng nhập đã tồn tại.", HttpStatus.CONFLICT),
    DUPLICATE_EMAIL(1005, "Email đã tồn tại.", HttpStatus.CONFLICT),
    VALIDATION_ERROR(1006, "Dữ liệu không hợp lệ.", HttpStatus.BAD_REQUEST),
    REFRESH_TOKEN_NOT_FOUND(1007, "Refresh token không tồn tại.", HttpStatus.NOT_FOUND),
    REFRESH_TOKEN_EXPIRED(1008, "Refresh token đã hết hạn.", HttpStatus.UNAUTHORIZED),
    DOCTOR_NOT_FOUND(1009, "Không tìm thấy bác sĩ.", HttpStatus.NOT_FOUND),
    PATIENT_NOT_FOUND(1010, "Không tìm thấy bệnh nhân.", HttpStatus.NOT_FOUND),
    TIME_SLOT_NOT_FOUND(1011, "Không tìm thấy slot khám.", HttpStatus.NOT_FOUND),
    TIME_SLOT_NOT_AVAILABLE(1012, "Slot này không thể đặt lịch.", HttpStatus.CONFLICT),
    TIME_SLOT_FULL(1013, "Slot này đã hết chỗ.", HttpStatus.CONFLICT),
    APPOINTMENT_ALREADY_EXISTS(1014, "Bạn đã có lịch hẹn tại slot này.", HttpStatus.CONFLICT),
    APPOINTMENT_NOT_FOUND(
            1015,
            "Không tìm thấy lịch hẹn.",
            HttpStatus.NOT_FOUND
    ),
    APPOINTMENT_NOT_CANCELLABLE(
            1016,
            "Lịch hẹn này không thể hủy.",
            HttpStatus.CONFLICT
    ),
    SLOT_COUNTER_INCONSISTENT(
            1017,
            "Số chỗ đã đặt của slot không hợp lệ.",
            HttpStatus.INTERNAL_SERVER_ERROR
    ),
    APPOINTMENT_NOT_COMPLETABLE(
            1018,
            "Lịch hẹn này không thể hoàn thành.",
            HttpStatus.CONFLICT
    ),
    CONCURRENT_MODIFICATION(
            1019,
            "Dữ liệu đang được cập nhật bởi yêu cầu khác. Vui lòng thử lại.",
            HttpStatus.CONFLICT
    ),
    RESOURCE_LOCKED(
            1020,
            "Hệ thống đang bận xử lý ca khám này. Vui lòng thử lại sau.",
            HttpStatus.CONFLICT
    ),
    DATA_CONFLICT(
            1021,
            "Dữ liệu xung đột với ràng buộc hệ thống.",
            HttpStatus.CONFLICT
    ),

    // ===== LỖI HỆ THỐNG (9999) =====
    UNKNOWN_ERROR(9999, "Lỗi hệ thống không xác định.", HttpStatus.INTERNAL_SERVER_ERROR);
    private final int code;
    private final String message;
    private final HttpStatus httpStatus;
    ErrorCode(int code, String message, HttpStatus httpStatus) {
        this.code = code;
        this.message = message;
        this.httpStatus = httpStatus;
    }
}
