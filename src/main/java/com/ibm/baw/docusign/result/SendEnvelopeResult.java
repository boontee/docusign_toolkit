package com.ibm.baw.docusign.result;

/**
 * Result of a {@code DocuSignServiceFacade.sendEnvelope()} call.
 *
 * <h3>BAW ANY-type output mapping</h3>
 * <pre>
 *   var r = outputObject;
 *   if (r.isSuccess()) {
 *     tw.local.envelopeId = r.getEnvelopeId();
 *     tw.local.status     = r.getStatus();
 *   } else {
 *     tw.local.envError   = r.getErrorCode() + ": " + r.getErrorMessage();
 *   }
 * </pre>
 */
public class SendEnvelopeResult {

    private boolean success;
    private String  errorCode;
    private String  errorMessage;

    // API fields
    private String envelopeId;
    private String status;
    private String statusDateTime;
    private String uri;

    public SendEnvelopeResult() {}

    // ── Success factory ───────────────────────────────────────────────────────

    public static SendEnvelopeResult ok(String envelopeId, String status,
                                        String statusDateTime, String uri) {
        SendEnvelopeResult r = new SendEnvelopeResult();
        r.success        = true;
        r.envelopeId     = envelopeId;
        r.status         = status         != null ? status         : "";
        r.statusDateTime = statusDateTime != null ? statusDateTime : "";
        r.uri            = uri            != null ? uri            : "";
        r.errorCode      = "";
        r.errorMessage   = "";
        return r;
    }

    // ── Error factory ─────────────────────────────────────────────────────────

    public static SendEnvelopeResult error(String errorCode, String errorMessage) {
        SendEnvelopeResult r = new SendEnvelopeResult();
        r.success      = false;
        r.errorCode    = errorCode    != null ? errorCode    : "ENVELOPE_ERROR";
        r.errorMessage = errorMessage != null ? errorMessage : "";
        r.envelopeId   = "";
        r.status       = "";
        r.statusDateTime = "";
        r.uri          = "";
        return r;
    }

    // ── Accessors ─────────────────────────────────────────────────────────────

    public boolean isSuccess()        { return success; }
    public String  getErrorCode()     { return errorCode; }
    public String  getErrorMessage()  { return errorMessage; }
    public String  getEnvelopeId()    { return envelopeId; }
    public String  getStatus()        { return status; }
    public String  getStatusDateTime(){ return statusDateTime; }
    public String  getUri()           { return uri; }

    @Override
    public String toString() {
        return success
            ? "SendEnvelopeResult{OK, envelopeId=" + envelopeId + ", status=" + status + "}"
            : "SendEnvelopeResult{ERROR, code=" + errorCode + ", msg=" + errorMessage + "}";
    }
}
