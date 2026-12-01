package com.company.board;

import java.util.Map;
import org.springframework.http.*;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
class ApiErrors {
    @ExceptionHandler(AuthenticationException.class) ResponseEntity<Map<String,String>> auth() { return error(HttpStatus.UNAUTHORIZED,"아이디 또는 비밀번호가 올바르지 않습니다."); }
    @ExceptionHandler(MethodArgumentNotValidException.class) ResponseEntity<Map<String,String>> validation() { return error(HttpStatus.BAD_REQUEST,"입력값을 확인해 주세요."); }
    @ExceptionHandler(MaxUploadSizeExceededException.class) ResponseEntity<Map<String,String>> upload() { return error(HttpStatus.PAYLOAD_TOO_LARGE,"파일은 10MB 이하이어야 합니다."); }
    @ExceptionHandler(ResponseStatusException.class) ResponseEntity<Map<String,String>> status(ResponseStatusException e) {
        return ResponseEntity.status(e.getStatusCode()).body(Map.of("message",e.getReason()==null ? "요청을 처리할 수 없습니다." : e.getReason()));
    }
    private ResponseEntity<Map<String,String>> error(HttpStatus status,String message) { return ResponseEntity.status(status).body(Map.of("message",message)); }
}
