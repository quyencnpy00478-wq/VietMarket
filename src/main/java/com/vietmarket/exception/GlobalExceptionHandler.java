package com.vietmarket.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.util.Map;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Bắt lỗi toàn cục: mọi exception văng ra từ controller đều rơi vào đây
 * và được hiển thị bằng một trang lỗi thân thiện thay vì stack trace trắng.
 */
@ControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    /** 404 - không tìm thấy dữ liệu / trang / tài nguyên tĩnh.
     *
     *  SỬA LỖI: Spring Boot 3.2+ ném NoResourceFoundException (thay vì
     *  NoHandlerFoundException) khi URL không khớp controller nào và cũng không
     *  phải tài nguyên tĩnh. Trước đây nó rơi vào handler Exception chung nên
     *  trả 500 thay vì 404. Thêm vào danh sách này để trả 404 đúng chuẩn. */
    private boolean wantsJson(HttpServletRequest request) {
        String accept = request.getHeader("Accept");
        String xrw = request.getHeader("X-Requested-With");
        String uri = request.getRequestURI();
        return (accept != null && accept.contains(MediaType.APPLICATION_JSON_VALUE))
                || "XMLHttpRequest".equalsIgnoreCase(xrw)
                || (uri != null && (uri.endsWith("/send-ajax") || uri.endsWith("/poll") || uri.endsWith("/conversations-poll")));
    }

    @ExceptionHandler({NotFoundException.class, NoHandlerFoundException.class, NoResourceFoundException.class})
    public Object handleNotFound(Exception ex, Model model, HttpServletRequest request, jakarta.servlet.http.HttpServletResponse resp) {
        String msg = ex.getMessage() != null ? ex.getMessage()
                : "Đường dẫn bạn truy cập không tồn tại hoặc nội dung đã bị xóa.";
        if (wantsJson(request)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("ok", false, "message", msg));
        }
        resp.setStatus(HttpStatus.NOT_FOUND.value());
        model.addAttribute("status", 404);
        model.addAttribute("errorTitle", "Không tìm thấy trang hoặc dữ liệu");
        model.addAttribute("errorMessage", msg);
        model.addAttribute("path", request.getRequestURI());
        return "error";
    }

    /** 403 - không có quyền. */
    @ExceptionHandler(ForbiddenException.class)
    public Object handleForbidden(ForbiddenException ex, Model model, HttpServletRequest request, jakarta.servlet.http.HttpServletResponse resp) {
        if (wantsJson(request)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("ok", false, "message", ex.getMessage()));
        }
        resp.setStatus(HttpStatus.FORBIDDEN.value());
        model.addAttribute("status", 403);
        model.addAttribute("errorTitle", "Bạn không có quyền truy cập");
        model.addAttribute("errorMessage", ex.getMessage());
        model.addAttribute("path", request.getRequestURI());
        return "error";
    }

    /** Lỗi nghiệp vụ - hiển thị thông báo rõ ràng cho người dùng. */
    @ExceptionHandler(BusinessException.class)
    public Object handleBusiness(BusinessException ex, Model model, HttpServletRequest request, jakarta.servlet.http.HttpServletResponse resp) {
        if (wantsJson(request)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("ok", false, "message", ex.getMessage()));
        }
        resp.setStatus(HttpStatus.BAD_REQUEST.value());
        model.addAttribute("status", 400);
        model.addAttribute("errorTitle", "Thao tác không hợp lệ");
        model.addAttribute("errorMessage", ex.getMessage());
        model.addAttribute("path", request.getRequestURI());
        return "error";
    }

    /** Gọi sai HTTP method (ví dụ POST vào URL chỉ hỗ trợ GET) -> 405, KHÔNG phải 500. */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public Object handleMethodNotSupported(HttpRequestMethodNotSupportedException ex, Model model,
                                           HttpServletRequest request, jakarta.servlet.http.HttpServletResponse resp) {
        String msg = "Đường dẫn \"" + request.getRequestURI()
                + "\" không nhận phương thức " + ex.getMethod()
                + ". Vui lòng quay lại và thực hiện thao tác từ giao diện.";
        if (wantsJson(request)) {
            return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(Map.of("ok", false, "message", msg));
        }
        resp.setStatus(HttpStatus.METHOD_NOT_ALLOWED.value());
        model.addAttribute("status", 405);
        model.addAttribute("errorTitle", "Phương thức không được hỗ trợ");
        model.addAttribute("errorMessage", msg);
        model.addAttribute("path", request.getRequestURI());
        return "error";
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public Object handleTypeMismatch(MethodArgumentTypeMismatchException ex, Model model,
                                     HttpServletRequest request, jakarta.servlet.http.HttpServletResponse resp) {
        String msg = "Giá trị của \"" + ex.getName()
                + "\" không đúng định dạng. Vui lòng kiểm tra lại bộ lọc và thử lại.";
        if (wantsJson(request)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("ok", false, "message", msg));
        }
        resp.setStatus(HttpStatus.BAD_REQUEST.value());
        model.addAttribute("status", 400);
        model.addAttribute("errorTitle", "Tham số không hợp lệ");
        model.addAttribute("errorMessage", msg);
        model.addAttribute("path", request.getRequestURI());
        return "error";
    }

    /** Thiếu tham số bắt buộc trong form (ví dụ gửi thiếu productId). */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public Object handleMissingParam(MissingServletRequestParameterException ex, Model model,
                                     HttpServletRequest request, jakarta.servlet.http.HttpServletResponse resp) {
        String msg = "Thiếu tham số \"" + ex.getParameterName()
                + "\". Vui lòng quay lại trang trước và thực hiện lại thao tác.";
        if (wantsJson(request)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("ok", false, "message", msg));
        }
        resp.setStatus(HttpStatus.BAD_REQUEST.value());
        model.addAttribute("status", 400);
        model.addAttribute("errorTitle", "Thiếu dữ liệu gửi lên");
        model.addAttribute("errorMessage", msg);
        model.addAttribute("path", request.getRequestURI());
        return "error";
    }

    /** File upload quá lớn. */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Object handleUploadSize(Model model, HttpServletRequest request, jakarta.servlet.http.HttpServletResponse resp) {
        String msg = "Tệp tải lên vượt quá giới hạn 10 MB mỗi tệp. Vui lòng chọn tệp nhỏ hơn.";
        if (wantsJson(request)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("ok", false, "message", msg));
        }
        resp.setStatus(HttpStatus.BAD_REQUEST.value());
        model.addAttribute("status", 400);
        model.addAttribute("errorTitle", "File quá lớn");
        model.addAttribute("errorMessage", msg);
        model.addAttribute("path", request.getRequestURI());
        return "error";
    }

    /** Mọi lỗi còn lại - ghi log để debug, người dùng thấy trang 500 thân thiện. */
    @ExceptionHandler(Exception.class)
    public Object handleAll(Exception ex, Model model, HttpServletRequest request, jakarta.servlet.http.HttpServletResponse resp) {
        log.error("Lỗi không xử lý được tại {}", request.getRequestURI(), ex);
        if (wantsJson(request)) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("ok", false, "message", "Hệ thống gặp sự cố khi xử lý yêu cầu. Vui lòng thử lại."));
        }
        resp.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
        model.addAttribute("status", 500);
        model.addAttribute("errorTitle", "Đã xảy ra lỗi");
        model.addAttribute("errorMessage", "Hệ thống gặp sự cố khi xử lý yêu cầu. Vui lòng thử lại.");
        model.addAttribute("path", request.getRequestURI());
        return "error";
    }
}
