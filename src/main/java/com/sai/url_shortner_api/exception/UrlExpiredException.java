package com.sai.url_shortner_api.exception;

public class UrlExpiredException extends RuntimeException{

    public UrlExpiredException(String message){
        super(message);
    }
}
