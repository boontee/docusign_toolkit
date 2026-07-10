package com.ibm.baw.docusign.exception;

/**
 * Unchecked exception thrown by all DocuSign service operations.
 *
 * <p>Wraps underlying SDK {@link com.docusign.esign.client.ApiException} and any
 * configuration / validation failures so callers need only catch one type.
 *
 * <p>Compatible with both IBM BAW traditional (WAS JVM) and container (CP4BA)
 * deployments — no framework dependency.
 */
public class DocuSignException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** Short machine-readable code for process-level error handling in BAW. */
    private final String errorCode;

    /** HTTP status returned by DocuSign, or -1 when not applicable. */
    private final int httpStatus;

    public DocuSignException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
        this.httpStatus = -1;
    }

    public DocuSignException(String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
        this.httpStatus = -1;
    }

    public DocuSignException(String errorCode, int httpStatus, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
        this.httpStatus = httpStatus;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public int getHttpStatus() {
        return httpStatus;
    }

    @Override
    public String toString() {
        return "DocuSignException{errorCode='" + errorCode + "', httpStatus=" + httpStatus
                + ", message='" + getMessage() + "'}";
    }
}
