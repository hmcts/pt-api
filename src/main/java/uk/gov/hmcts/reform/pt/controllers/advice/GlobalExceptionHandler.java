package uk.gov.hmcts.reform.pt.controllers.advice;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import uk.gov.hmcts.reform.pt.exception.DocumentDeletionException;
import uk.gov.hmcts.reform.pt.exception.IdamException;
import uk.gov.hmcts.reform.pt.idam.UpstreamThrottling;

@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private final UpstreamThrottling upstreamThrottling;

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<String> handle(IllegalStateException e) {
        return ResponseEntity
            .status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(e.getMessage());
    }

    @ExceptionHandler(IdamException.class)
    public ResponseEntity<ErrorResponse> handleIdamException(IdamException ex) {
        log.warn("IDAM call failed", ex);
        if (upstreamThrottling.isUpstreamUnavailable(ex)) {
            return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .header(HttpHeaders.RETRY_AFTER, upstreamThrottling.retryAfterSeconds())
                .body(new ErrorResponse("Authentication service temporarily unavailable, please retry"));
        }
        // Generic message to avoid leaking upstream OAuth2 error descriptions / internal URLs.
        return ResponseEntity
            .status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(new ErrorResponse("Authentication service error"));
    }

    @ExceptionHandler(DocumentDeletionException.class)
    public ResponseEntity<ErrorResponse> handleDocumentDeletion(DocumentDeletionException ex) {
        log.warn("Document deletion failed", ex);
        return ResponseEntity
            .status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(new ErrorResponse("Unable to delete document"));
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(@NonNull HttpMessageNotReadableException ex,
                                                                  @NonNull HttpHeaders headers,
                                                                  @NonNull HttpStatusCode status,
                                                                  @NonNull WebRequest request) {
        log.error("Unreadable request body on {}", request.getDescription(false), ex);
        return super.handleHttpMessageNotReadable(ex, headers, status, request);
    }
}
