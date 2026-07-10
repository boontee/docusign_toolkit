package com.ibm.baw.docusign.model;

import java.util.List;

/**
 * Request parameters for sending a DocuSign envelope.
 * Plain Java — no framework annotations, no Lombok.
 */
public class SendEnvelopeRequest {

    private String             accessToken;
    private String             accountId;
    private String             baseUri;
    private String             emailSubject;
    private String             status = "sent";
    private List<DocumentInfo>  documents;
    private List<RecipientInfo> recipients;

    public SendEnvelopeRequest() {}

    /** Bearer token from the authentication step. */
    public String             getAccessToken()              { return accessToken; }
    public void               setAccessToken(String v)      { this.accessToken = v; }

    /** DocuSign account ID from the authentication response. */
    public String             getAccountId()                { return accountId; }
    public void               setAccountId(String v)        { this.accountId = v; }

    /** DocuSign REST API base URI from the authentication response. */
    public String             getBaseUri()                  { return baseUri; }
    public void               setBaseUri(String v)          { this.baseUri = v; }

    /** Subject line of the DocuSign notification email. */
    public String             getEmailSubject()             { return emailSubject; }
    public void               setEmailSubject(String v)     { this.emailSubject = v; }

    /**
     * Envelope creation status.
     * {@code "sent"} dispatches immediately; {@code "created"} saves as a draft.
     * Defaults to {@code "sent"}.
     */
    public String             getStatus()                   { return status; }
    public void               setStatus(String v)           { this.status = v; }

    /** One or more documents to include. Each must have Base64-encoded content. */
    public List<DocumentInfo>  getDocuments()               { return documents; }
    public void                setDocuments(List<DocumentInfo> v) { this.documents = v; }

    /** One or more signer recipients. */
    public List<RecipientInfo> getRecipients()              { return recipients; }
    public void                setRecipients(List<RecipientInfo> v) { this.recipients = v; }
}
