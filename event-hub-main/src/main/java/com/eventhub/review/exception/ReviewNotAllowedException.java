package com.eventhub.review.exception;

public class ReviewNotAllowedException extends RuntimeException
{
    public ReviewNotAllowedException(String message)
    {
        super(message);
    }
}
