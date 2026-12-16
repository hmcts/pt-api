package uk.gov.hmcts.reform.pt.feesandpay.controller.advice;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import uk.gov.hmcts.reform.pt.feesandpay.controller.FeeController;
import uk.gov.hmcts.reform.pt.controllers.advice.ErrorResponse;
import uk.gov.hmcts.reform.pt.feesandpay.exception.FeeNotFoundException;

import static org.springframework.http.HttpStatus.BAD_GATEWAY;

@Slf4j
@RestControllerAdvice(assignableTypes = FeeController.class)
public class FeeControllerExceptionHandler {

    @ExceptionHandler(FeeNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleFeeNotFound(FeeNotFoundException ex) {
        log.warn(ex.getMessage());
        return ResponseEntity.status(BAD_GATEWAY).body(new ErrorResponse("Unable to retrieve fee"));
    }
}
