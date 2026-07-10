package com.ibm.baw.docusign.result;

/**
 * Result of a {@code DocuSignServiceFacade.getEnvelopeStatus()} call.
 *
 * <h3>BAW ANY-type output mapping</h3>
 * <pre>
 *   var r = outputObject;
 *   if (r.isSuccess()) {
 *     tw.local.status            = r.getStatus();
 *     tw.local.completedDateTime = r.getCompletedDateTime();
 *   } else {
 *     tw.local.statusError = r.getErrorCode() + ": " + r.getErrorMessage();
 *   }
 * </pre>
 */
public class EnvelopeStatusResult {

    private boolean success;
    private String  errorCode;
    private String  errorMessage;

    // API fields
    private String envelopeId;
    private String status;
    private String statusChangedDateTime;
    private String emailSubject;
    private String sentDateTime;
    private String completedDateTime;
    private String expirationDateTime;
    private String senderName;
    private String senderEmail;

    public EnvelopeStatusResult() {}

    // ── Success factory ───────────────────────────────────────────────────────

    public static EnvelopeStatusResult ok(
            String envelopeId,
            String status,
            String statusChangedDateTime,
            String emailSubject,
            String sentDateTime,
            String completedDateTime,
            String expirationDateTime,
            String senderName,
            String senderEmail) {

        EnvelopeStatusResult r = new EnvelopeStatusResult();
        r.success              = true;
        r.envelopeId           = s(envelopeId);
        r.status               = s(status);
        r.statusChangedDateTime = s(statusChangedDateTime);
        r.emailSubject         = s(emailSubject);
        r.sentDateTime         = s(sentDateTime);
        r.completedDateTime    = s(completedDateTime);
        r.expirationDateTime   = s(expirationDateTime);
        r.senderName           = s(senderName);
        r.senderEmail          = s(senderEmail);
        r.errorCode            = "";
        r.errorMessage         = "";
        return r;
    }

    // ── Error factory ─────────────────────────────────────────────────────────

    public static EnvelopeStatusResult error(String errorCode, String errorMessage) {
        EnvelopeStatusResult r = new EnvelopeStatusResult();
        r.success      = false;
        r.errorCode    = errorCode    != null ? errorCode    : "STATUS_ERROR";
        r.errorMessage = errorMessage != null ? errorMessage : "";
        r.envelopeId = r.status = r.statusChangedDateTime = r.emailSubject
                     = r.sentDateTime = r.completedDateTime = r.expirationDateTime
                     = r.senderName = r.senderEmail = "";
        return r;
    }

    // ── Accessors ─────────────────────────────────────────────────────────────

    public boolean isSuccess()                { return success; }
    public String  getErrorCode()             { return errorCode; }
    public String  getErrorMessage()          { return errorMessage; }
    public String  getEnvelopeId()            { return envelopeId; }
    public String  getStatus()                { return status; }
    public String  getStatusChangedDateTime() { return statusChangedDateTime; }
    public String  getEmailSubject()          { return emailSubject; }
    public String  getSentDateTime()          { return sentDateTime; }
    public String  getCompletedDateTime()     { return completedDateTime; }
    public String  getExpirationDateTime()    { return expirationDateTime; }
    public String  getSenderName()            { return senderName; }
    public String  getSenderEmail()           { return senderEmail; }

    private static String s(String v) { return v != null ? v : ""; }

    @Override
    public String toString() {
        return success
            ? "EnvelopeStatusResult{OK, envelopeId=" + envelopeId + ", status=" + status + "}"
            : "EnvelopeStatusResult{ERROR, code=" + errorCode + ", msg=" + errorMessage + "}";
    }
}
