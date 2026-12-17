package uk.gov.hmcts.reform.pt.exception;

public class DocumentDeletionException extends RuntimeException {
    public DocumentDeletionException(String message, Throwable cause) {
        super(message, cause);
    }
}
