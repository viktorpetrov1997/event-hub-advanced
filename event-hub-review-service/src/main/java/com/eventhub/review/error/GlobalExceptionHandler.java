package com.eventhub.review.error;

import com.eventhub.review.exception.ReviewAccessDeniedException;
import com.eventhub.review.exception.ReviewAlreadyExistsException;
import com.eventhub.review.exception.ReviewNotFoundException;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler
{
    @ExceptionHandler(ReviewNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNotFound(ReviewNotFoundException ex)
    {
        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(ReviewAccessDeniedException.class)
    public ResponseEntity<ApiErrorResponse> handleForbidden(ReviewAccessDeniedException ex)
    {
        return buildErrorResponse(HttpStatus.FORBIDDEN, ex.getMessage());
    }

    @ExceptionHandler(ReviewAlreadyExistsException.class)
    public ResponseEntity<ApiErrorResponse> handleConflict(ReviewAlreadyExistsException ex)
    {
        return buildErrorResponse(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler({
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class,
            HttpMessageNotReadableException.class
    })
    public ResponseEntity<ApiErrorResponse> handleBadRequest()
    {
        return buildErrorResponse(HttpStatus.BAD_REQUEST, "The request contains an invalid or missing value.");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpected(Exception ex)
    {
        if(ex instanceof ErrorResponse errorResponse)
        {
            return buildErrorResponse(errorResponse.getStatusCode(), ex.getMessage());
        }

        log.error("Unexpected error", ex);

        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred.");
    }

    private ResponseEntity<ApiErrorResponse> buildErrorResponse(HttpStatusCode status, String message)
    {
        HttpStatus httpStatus = HttpStatus.resolve(status.value());

        ApiErrorResponse body = ApiErrorResponse.builder()
                .status(status.value())
                .error(httpStatus != null ? httpStatus.getReasonPhrase() : null)
                .message(message)
                .timestamp(LocalDateTime.now())
                .build();

        return ResponseEntity.status(status).body(body);
    }
}
