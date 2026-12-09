package com.shopsphere.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiError> notFound(ResourceNotFoundException e,HttpServletRequest r){return response(404,"NOT_FOUND",e,r,null);}
    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<ApiError> duplicate(DuplicateResourceException e,HttpServletRequest r){return response(409,"DUPLICATE_RESOURCE",e,r,null);}
    @ExceptionHandler(InsufficientStockException.class)
    public ResponseEntity<ApiError> stock(InsufficientStockException e,HttpServletRequest r){return response(422,"INSUFFICIENT_STOCK",e,r,null);}
    @ExceptionHandler({InvalidOrderException.class,IllegalArgumentException.class})
    public ResponseEntity<ApiError> invalid(RuntimeException e,HttpServletRequest r){return response(400,"INVALID_REQUEST",e,r,null);}
    @ExceptionHandler(UnauthorizedOperationException.class)
    public ResponseEntity<ApiError> unauthorized(UnauthorizedOperationException e,HttpServletRequest r){return response(403,"UNAUTHORIZED_OPERATION",e,r,null);}
    @ExceptionHandler(PaymentProcessingException.class)
    public ResponseEntity<ApiError> payment(PaymentProcessingException e,HttpServletRequest r){return response(422,"PAYMENT_PROCESSING_ERROR",e,r,null);}
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> denied(AccessDeniedException e,HttpServletRequest r){return response(403,"FORBIDDEN",e,r,null);}
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> validation(MethodArgumentNotValidException e,HttpServletRequest r){
        Map<String,String> fields=new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors().forEach(f->fields.put(f.getField(),f.getDefaultMessage()));
        return response(400,"VALIDATION_ERROR",new RuntimeException("Request validation failed"),r,fields);
    }
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiError> constraint(ConstraintViolationException e,HttpServletRequest r){
        Map<String,String> fields=new LinkedHashMap<>();
        e.getConstraintViolations().forEach(v->fields.put(v.getPropertyPath().toString(),v.getMessage()));
        return response(400,"VALIDATION_ERROR",new RuntimeException("Request validation failed"),r,fields);
    }
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> data(DataIntegrityViolationException e,HttpServletRequest r){
        return response(409,"DATABASE_CONFLICT",new RuntimeException("Data conflicts with an existing record"),r,null);
    }
    private ResponseEntity<ApiError> response(int status,String code,RuntimeException e,HttpServletRequest r,Map<String,String> fields){
        return ResponseEntity.status(status).body(new ApiError(Instant.now(),status,code,e.getMessage(),r.getRequestURI(),fields));
    }
}
