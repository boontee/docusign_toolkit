package com.ibm.baw.docusign.result;

/**
 * Result of a {@code DocuSignServiceFacade.authenticate()} call.
 *
 * <h3>BAW ANY-type output mapping</h3>
 * <pre>
 *   var r = outputObject; // mapped to ANY process variable
 *   if (r.isSuccess()) {
 *     tw.local.accessToken = r.getAccessToken();
 *     tw.local.accountId   = r.getAccountId();
 *     tw.local.baseUri     = r.getBaseUri();
 *   } else {
 *     tw.local.authError   = r.getErrorCode() + ": " + r.getErrorMessage();
 *   }
 * </pre>
 */
public class AuthResult {

    private boolean success;
    private String  errorCode;
    private String  errorMessage;

    // API fields
    private String accessToken;
    private String tokenType;
    private long   expiresIn;
    private String accountId;
    private String baseUri;

    /** No-arg constructor required for BAW ANY binding. */
    public AuthResult() {}

    // ── Success factory ───────────────────────────────────────────────────────

    public static AuthResult ok(String accessToken, String tokenType,
                                long expiresIn, String accountId, String baseUri) {
        AuthResult r = new AuthResult();
        r.success     = true;
        r.accessToken = accessToken;
        r.tokenType   = tokenType;
        r.expiresIn   = expiresIn;
        r.accountId   = accountId;
        r.baseUri     = baseUri;
        r.errorCode   = "";
        r.errorMessage = "";
        return r;
    }

    // ── Error factory ─────────────────────────────────────────────────────────

    public static AuthResult error(String errorCode, String errorMessage) {
        AuthResult r = new AuthResult();
        r.success      = false;
        r.errorCode    = errorCode   != null ? errorCode    : "AUTH_ERROR";
        r.errorMessage = errorMessage != null ? errorMessage : "";
        r.accessToken  = "";
        r.tokenType    = "";
        r.expiresIn    = -1L;
        r.accountId    = "";
        r.baseUri      = "";
        return r;
    }

    // ── Accessors ─────────────────────────────────────────────────────────────

    public boolean isSuccess()      { return success; }
    public String  getErrorCode()   { return errorCode; }
    public String  getErrorMessage(){ return errorMessage; }
    public String  getAccessToken() { return accessToken; }
    public String  getTokenType()   { return tokenType; }
    public long    getExpiresIn()   { return expiresIn; }
    public String  getAccountId()   { return accountId; }
    public String  getBaseUri()     { return baseUri; }

    @Override
    public String toString() {
        return success
            ? "AuthResult{OK, accountId=" + accountId + ", baseUri=" + baseUri + "}"
            : "AuthResult{ERROR, code=" + errorCode + ", msg=" + errorMessage + "}";
    }
}
