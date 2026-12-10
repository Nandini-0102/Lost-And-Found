package com.campus.lostandfound.config;

import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.dao.DataIntegrityViolationException;

@ControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String handleTooLarge(Model model) {
        model.addAttribute("error", "Photo is too large. Maximum allowed size is 2 MB.");
        return "error/general";
    }

    @ExceptionHandler({IllegalArgumentException.class, DataIntegrityViolationException.class})
    public String handleInvalidSubmission(Model model) {
        model.addAttribute("error", "The request could not be saved. Check the submitted values and try again.");
        return "error/general";
    }
}
