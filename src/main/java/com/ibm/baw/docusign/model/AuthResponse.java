package com.ibm.baw.docusign.model;

/**
 * Result of a successful DocuSign JWT authentication.
 * Plain Java — no framework annotations, no Lombok.
 */
public class AuthResponse {

    private String accessToken;
    private String tokenType;
    private long   expiresIn;
    private String accountId;
    private String baseUri;

    public AuthResponse() {}

    public AuthResponse(String accessToken, String tokenType, long expiresIn,
                        String accountId, String baseUri) {
        this.accessToken = accessToken;
        this.tokenType   = tokenType;
        this.expiresIn   = expiresIn;
        this.accountId   = accountId;
        this.baseUri     = baseUri;
    }

    /** Bearer access token to use in subsequent API calls. */
    public String getAccessToken()              { return accessToken; }
    public void   setAccessToken(String v)      { this.accessToken = v; }

    /** Always {@code "Bearer"} for DocuSign OAuth. */
    public String getTokenType()                { return tokenType; }
    public void   setTokenType(String v)        { this.tokenType = v; }

    /** Seconds until the token expires. */
    public long   getExpiresIn()               { return expiresIn; }
    public void   setExpiresIn(long v)         { this.expiresIn = v; }

    /** DocuSign account ID for subsequent API calls. */
    public String getAccountId()                { return accountId; }
    public void   setAccountId(String v)        { this.accountId = v; }

    /**
     * DocuSign REST API base URI, e.g. {@code https://na4.docusign.net/restapi}.
     * Use this value as the {@code baseUri} parameter in envelope and status calls.
     */
    public String getBaseUri()                  { return baseUri; }
    public void   setBaseUri(String v)          { this.baseUri = v; }
}
