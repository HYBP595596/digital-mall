package org.example.biyeshejibackend.common;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.example.biyeshejibackend.config.OperLogInterceptor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.http.converter.HttpMessageNotReadableException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 标记本次请求业务失败：Spring MVC 在异常被 @RestControllerAdvice 处理后调用
     * afterCompletion 时可能传入 ex=null，OperLogInterceptor 据此给操作日志标题追加 [失败]。
     */
    private void markOperLogFailed() {
        ServletRequestAttributes attrs =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs != null) {
            HttpServletRequest req = attrs.getRequest();
            req.setAttribute(OperLogInterceptor.OPER_LOG_FAILED_ATTR, Boolean.TRUE);
        }
    }

    // 1. 参数校验异常 (@Valid 触发的异常) -> 400
    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    public ResponseEntity<Result<?>> handleValidException(Exception e) {
        markOperLogFailed();
        String msg = "参数校验失败";
        if (e instanceof MethodArgumentNotValidException ex) {
            msg = ex.getBindingResult().getFieldError() != null ? ex.getBindingResult().getFieldError().getDefaultMessage() : msg;
        } else if (e instanceof BindException ex) {
            msg = ex.getBindingResult().getFieldError() != null ? ex.getBindingResult().getFieldError().getDefaultMessage() : msg;
        }
        log.warn("参数校验异常: {}", msg);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Result.error(400, msg));
    }

    // 2. 404 异常 (Spring Boot 3.2+ 抛出 NoResourceFoundException) -> 404
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Result<?>> handle404(NoResourceFoundException e) {
        markOperLogFailed();
        log.warn("资源未找到: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Result.error(404, "请求的接口不存在"));
    }

    // 3. 请求方式不支持 (比如用 GET 请求了 POST 接口) -> 405
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Result<?>> handle405(HttpRequestMethodNotSupportedException e) {
        markOperLogFailed();
        log.warn("请求方式不支持: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(Result.error(405, "请求方式不支持"));
    }

    // 4. JSON 解析错误 (比如前端传了非法的 JSON 字符串) -> 400
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Result<?>> handleJsonParseError(HttpMessageNotReadableException e) {
        markOperLogFailed();
        log.warn("JSON解析失败: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Result.error(400, "请求体格式错误，请检查JSON格式"));
    }

    // 5. 参数类型不匹配 (比如 ?current=abc 传了非数字) -> 400
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Result<?>> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        markOperLogFailed();
        log.warn("参数类型不匹配: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Result.error(400, "参数类型错误：" + e.getName()));
    }

    // 6. 业务异常：用 HTTP 200 + 业务 code，前端 http.ts 只判断 body.code
    @ExceptionHandler(BizException.class)
    public ResponseEntity<Result<?>> handleBiz(BizException e) {
        markOperLogFailed();
        log.warn("业务异常: code={} msg={}", e.getCode(), e.getMessage());
        return ResponseEntity.ok(Result.error(e.getCode(), e.getMessage()));
    }

    // 7. 兜底异常，真正的服务器报错 -> 500
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<?>> handleException(Exception e) {
        markOperLogFailed();
        log.error("系统未知异常", e); // 真正的 500 才打 ERROR 和堆栈
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Result.error(500, "系统内部异常，请联系管理员"));
    }

    // 8. 媒体类型不支持 -> 415
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<Result<?>> handle415(HttpMediaTypeNotSupportedException e) {
        markOperLogFailed();
        log.warn("媒体类型不支持: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .body(Result.error(415, "不支持的请求格式，请使用 application/json"));
    }

    // 9. 缺少必填参数 -> 400
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Result<?>> handleMissingParam(MissingServletRequestParameterException e) {
        markOperLogFailed();
        log.warn("缺少参数: {}", e.getParameterName());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Result.error(400, "缺少必要参数：" + e.getParameterName()));
    }

    // 10. 上传文件超大小 -> 413（Spring 在进 Controller 前就拒了，属协议层错误）
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Result<?>> handleMaxUpload(MaxUploadSizeExceededException e) {
        markOperLogFailed();
        log.warn("上传文件超限: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(Result.error(413, "文件不能超过 5MB"));
    }

    // 11. multipart 缺 file 字段 -> 400
    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<Result<?>> handleMissingPart(MissingServletRequestPartException e) {
        markOperLogFailed();
        log.warn("缺少文件字段: {}", e.getRequestPartName());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Result.error(400, "请选择要上传的文件"));
    }

    // 12. multipart 其它畸形错误兜底 -> 400（否则落到 Exception -> 500）
    @ExceptionHandler(MultipartException.class)
    public ResponseEntity<Result<?>> handleMultipart(MultipartException e) {
        markOperLogFailed();
        log.warn("multipart 请求异常: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Result.error(400, "上传请求格式错误"));
    }
}
