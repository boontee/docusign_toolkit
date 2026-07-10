package com.ibm.baw.docusign.model;

/**
 * Request parameters for checking the status of a DocuSign envelope.
 * Plain Java — no framework annotations, no Lombok.
 */
public class EnvelopeStatusRequest {

    private String accessToken;
    private String accountId;
    private String baseUri;
    private String envelopeId;

    public EnvelopeStatusRequest() {}

    /** Bearer token from the authentication step. */
    public String getAccessToken()              { return accessToken; }
    public void   setAccessToken(String v)      { this.accessToken = v; }

    /** DocuSign account ID from the authentication response. */
    public String getAccountId()                { return accountId; }
    public void   setAccountId(String v)        { this.accountId = v; }

    /** DocuSign REST API base URI from the authentication response. */
    public String getBaseUri()                  { return baseUri; }
    public void   setBaseUri(String v)          { this.baseUri = v; }

    /** Envelope ID returned by the send-envelope step. */
    public String getEnvelopeId()               { return envelopeId; }
    public void   setEnvelopeId(String v)       { this.envelopeId = v; }
}
