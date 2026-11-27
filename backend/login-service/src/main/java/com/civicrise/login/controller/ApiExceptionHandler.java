package com.civicrise.login.controller;
import java.time.Instant;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
@RestControllerAdvice
public class ApiExceptionHandler {
 public record ApiError(Instant timestamp,int status,String error,String message) {}
 @ExceptionHandler(MethodArgumentNotValidException.class)
 public ResponseEntity<ApiError> invalid(MethodArgumentNotValidException e) {
  String m=e.getBindingResult().getFieldErrors().stream().map(x->x.getField()+": "+x.getDefaultMessage()).collect(Collectors.joining("; "));
  return ResponseEntity.badRequest().body(new ApiError(Instant.now(),400,HttpStatus.BAD_REQUEST.getReasonPhrase(),m));
 }
}
