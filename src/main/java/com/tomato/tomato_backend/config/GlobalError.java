package com.tomato.tomato_backend.config;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestControllerAdvice
public class GlobalError {
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<?> handle(RuntimeException e){
        String msg=e.getMessage()==null?"ERROR":e.getMessage();
        int code=msg.contains("NOT_FOUND")?404:msg.contains("FORBIDDEN")?403:400;
        return ResponseEntity.status(code).body(Map.of("error",Map.of("code",msg,"message",msg)));
    }
}