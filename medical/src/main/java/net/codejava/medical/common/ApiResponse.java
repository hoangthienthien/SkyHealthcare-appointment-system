package net.codejava.medical.common;

import com.fasterxml.jackson.annotation.JsonInclude;

/*
Wrapper thống nhất tất cả response trả về Client. Client (Mobile App) chỉ cần parse 1 format duy nhất
*/
@JsonInclude(JsonInclude.Include.NON_NULL) // Trường nào null thì không đưa vào JSON -> response gọn hơn
public record ApiResponse<T>(
    int code,
    String message,
    T result
){
    //thành công: code 1000
    public static <T> ApiResponse<T> success(T result){
        return new ApiResponse<>(1000, "SUCCESS", result);
    }

    //Lỗi kèm data
    public static <T> ApiResponse<T> errorWithData(int code, String message, T result){
        return new ApiResponse<>(code, message, result);
    }

    // lỗi không kèm data
    public static <T> ApiResponse<T> error(int code, String message){
        return new ApiResponse<>(code, message, null);
    }
}
