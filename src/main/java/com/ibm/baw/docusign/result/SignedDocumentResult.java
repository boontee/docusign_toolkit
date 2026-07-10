package com.ibm.baw.docusign.result;

/**
 * Result of a {@code DocuSignServiceFacade.getSignedDocument()} call.
 *
 * <h3>BAW ANY-type output mapping</h3>
 * <pre>
 *   var r = outputObject;
 *   if (r.isSuccess()) {
 *     tw.local.documentBase64 = r.getDocumentBase64();
 *     tw.local.documentName   = r.getDocumentName();
 *   } else {
 *     tw.local.docError = r.getErrorCode() + ": " + r.getErrorMessage();
 *   }
 * </pre>
 */
public class SignedDocumentResult {

    private boolean success;
    private String  errorCode;
    private String  errorMessage;

    // API fields
    private String envelopeId;
    private String documentId;
    private String documentName;
    private String mimeType;
    private String documentBase64;

    public SignedDocumentResult() {}

    // ── Success factory ───────────────────────────────────────────────────────

    public static SignedDocumentResult ok(String envelopeId, String documentBase64) {
        SignedDocumentResult r = new SignedDocumentResult();
        r.success        = true;
        r.envelopeId     = s(envelopeId);
        r.documentId     = "combined";
        r.documentName   = "envelope-" + s(envelopeId) + "-combined.pdf";
        r.mimeType       = "application/pdf";
        r.documentBase64 = s(documentBase64);
        r.errorCode      = "";
        r.errorMessage   = "";
        return r;
    }

    // ── Error factory ─────────────────────────────────────────────────────────

    public static SignedDocumentResult error(String errorCode, String errorMessage) {
        SignedDocumentResult r = new SignedDocumentResult();
        r.success        = false;
        r.errorCode      = errorCode    != null ? errorCode    : "DOCUMENT_ERROR";
        r.errorMessage   = errorMessage != null ? errorMessage : "";
        r.envelopeId     = "";
        r.documentId     = "";
        r.documentName   = "";
        r.mimeType       = "";
        r.documentBase64 = "";
        return r;
    }

    // ── Accessors ─────────────────────────────────────────────────────────────

    public boolean isSuccess()        { return success; }
    public String  getErrorCode()     { return errorCode; }
    public String  getErrorMessage()  { return errorMessage; }
    public String  getEnvelopeId()    { return envelopeId; }
    public String  getDocumentId()    { return documentId; }
    public String  getDocumentName()  { return documentName; }
    public String  getMimeType()      { return mimeType; }
    public String  getDocumentBase64(){ return documentBase64; }

    private static String s(String v) { return v != null ? v : ""; }

    @Override
    public String toString() {
        return success
            ? "SignedDocumentResult{OK, envelopeId=" + envelopeId
                + ", size=" + documentBase64.length() + " Base64 chars}"
            : "SignedDocumentResult{ERROR, code=" + errorCode + ", msg=" + errorMessage + "}";
    }
}
