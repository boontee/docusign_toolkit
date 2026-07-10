package com.ibm.baw.docusign.model;

/**
 * Request parameters for DocuSign JWT authentication.
 * Plain Java — no framework annotations, no Lombok.
 */
public class AuthRequest {

    private String integrationKey;
    private String userId;
    private String privateKey;
    private String oAuthBasePath;
    private long   expiresInSeconds = 3600L;
    private String scopes           = "signature impersonation";

    public AuthRequest() {}

    public String getIntegrationKey()              { return integrationKey; }
    public void   setIntegrationKey(String v)      { this.integrationKey = v; }

    public String getUserId()                      { return userId; }
    public void   setUserId(String v)              { this.userId = v; }

    /** RSA private key in PKCS#8 PEM format. Never hardcode — pass from process variable. */
    public String getPrivateKey()                  { return privateKey; }
    public void   setPrivateKey(String v)          { this.privateKey = v; }

    /** OAuth host, e.g. {@code account-d.docusign.com} (sandbox). */
    public String getOAuthBasePath()               { return oAuthBasePath; }
    public void   setOAuthBasePath(String v)       { this.oAuthBasePath = v; }

    /** Token lifetime in seconds. Maximum 3600. */
    public long   getExpiresInSeconds()            { return expiresInSeconds; }
    public void   setExpiresInSeconds(long v)      { this.expiresInSeconds = v; }

    /** Space-separated OAuth scopes, e.g. {@code "signature impersonation"}. */
    public String getScopes()                      { return scopes; }
    public void   setScopes(String v)              { this.scopes = v; }
}
