package com.ibm.baw.docusign.model;

/**
 * Result of a successful DocuSign envelope creation.
 * Plain Java — no framework annotations, no Lombok.
 */
public class SendEnvelopeResponse {

    private String envelopeId;
    private String status;
    private String statusDateTime;
    private String uri;

    public SendEnvelopeResponse() {}

    public SendEnvelopeResponse(String envelopeId, String status,
                                String statusDateTime, String uri) {
        this.envelopeId      = envelopeId;
        this.status          = status;
        this.statusDateTime  = statusDateTime;
        this.uri             = uri;
    }

    /** Unique envelope identifier assigned by DocuSign. */
    public String getEnvelopeId()               { return envelopeId; }
    public void   setEnvelopeId(String v)       { this.envelopeId = v; }

    /** Current envelope status, e.g. {@code "sent"} or {@code "created"}. */
    public String getStatus()                   { return status; }
    public void   setStatus(String v)           { this.status = v; }

    /** ISO-8601 timestamp of the status. */
    public String getStatusDateTime()           { return statusDateTime; }
    public void   setStatusDateTime(String v)   { this.statusDateTime = v; }

    /** Relative URI for accessing this envelope via the DocuSign REST API. */
    public String getUri()                      { return uri; }
    public void   setUri(String v)              { this.uri = v; }
}
