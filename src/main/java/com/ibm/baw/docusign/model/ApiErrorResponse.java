package com.ibm.baw.docusign.model;

import java.time.Instant;

/**
 * Standard error holder that callers can populate from a caught
 * {@link com.ibm.baw.docusign.exception.DocuSignException}.
 * Plain Java — no framework annotations, no Lombok.
 */
public class ApiErrorResponse {

    private int    status;
    private String errorCode;
    private String message;
    private String timestamp;

    public ApiErrorResponse() {
        this.timestamp = Instant.now().toString();
    }

    public ApiErrorResponse(int status, String errorCode, String message) {
        this.status    = status;
        this.errorCode = errorCode;
        this.message   = message;
        this.timestamp = Instant.now().toString();
    }

    /**
     * Convenience factory — builds a response directly from a
     * {@link com.ibm.baw.docusign.exception.DocuSignException}.
     */
    public static ApiErrorResponse from(
            com.ibm.baw.docusign.exception.DocuSignException e) {
        return new ApiErrorResponse(e.getHttpStatus(), e.getErrorCode(), e.getMessage());
    }

    public int    getStatus()                   { return status; }
    public void   setStatus(int v)              { this.status = v; }

    public String getErrorCode()                { return errorCode; }
    public void   setErrorCode(String v)        { this.errorCode = v; }

    public String getMessage()                  { return message; }
    public void   setMessage(String v)          { this.message = v; }

    public String getTimestamp()                { return timestamp; }
    public void   setTimestamp(String v)        { this.timestamp = v; }
}
