package com.etiqa.emoney.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.TransactionException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@ControllerAdvice
public class WebErrors {
    private static final Logger LOG = LoggerFactory.getLogger(WebErrors.class);

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    @ResponseStatus(HttpStatus.CONTENT_TOO_LARGE)
    public String uploadTooLarge(Model model) {
        model.addAttribute("title", "Evidence file is too large");
        model.addAttribute("message", "Choose a PDF, JPG or PNG of 2 MB or less and submit the form again.");
        model.addAttribute("returnUrl", "/payouts/new");
        return "error/message";
    }

    @ExceptionHandler({DataAccessException.class, TransactionException.class})
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public String databaseUnavailable(RuntimeException failure, Model model) {
        LOG.error("Unable to access payout application data", failure);
        model.addAttribute("title", "Records temporarily unavailable");
        model.addAttribute("message", "The application could not retrieve or save your records. Please try again shortly.");
        return "error/message";
    }
}
