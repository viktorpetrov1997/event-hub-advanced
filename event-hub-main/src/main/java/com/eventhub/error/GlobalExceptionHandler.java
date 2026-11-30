package com.eventhub.error;

import com.eventhub.booking.exception.BookingNotFoundException;
import com.eventhub.event.exception.EventAccessDeniedException;
import com.eventhub.event.exception.EventNotFoundException;
import com.eventhub.user.exception.UserNotFoundException;
import com.eventhub.venue.exception.VenueNotFoundException;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.ModelAndView;

@Slf4j
@ControllerAdvice
public class GlobalExceptionHandler
{
    @ExceptionHandler({
            EventNotFoundException.class,
            VenueNotFoundException.class,
            BookingNotFoundException.class,
            UserNotFoundException.class
    })
    public ModelAndView handleNotFound(RuntimeException ex)
    {
        return buildErrorView(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(EventAccessDeniedException.class)
    public ModelAndView handleForbidden(EventAccessDeniedException ex)
    {
        return buildErrorView(HttpStatus.FORBIDDEN, ex.getMessage());
    }

    @ExceptionHandler({
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class
    })
    public ModelAndView handleBadRequest()
    {
        return buildErrorView(HttpStatus.BAD_REQUEST, "The request contains an invalid or missing value.");
    }

    @ExceptionHandler(Exception.class)
    public ModelAndView handleUnexpected(Exception ex) throws Exception
    {
        if(ex instanceof AccessDeniedException)
        {
            throw ex;
        }

        if(ex instanceof ErrorResponse errorResponse)
        {
            return buildErrorView(errorResponse.getStatusCode(), null);
        }

        log.error("Unexpected error", ex);

        return buildErrorView(HttpStatus.INTERNAL_SERVER_ERROR, null);
    }

    private ModelAndView buildErrorView(HttpStatusCode status, String errorMessage)
    {
        ModelAndView modelAndView = new ModelAndView("error");
        modelAndView.setStatus(status);
        modelAndView.addObject("status", status.value());
        modelAndView.addObject("errorMessage", errorMessage);
        return modelAndView;
    }
}
