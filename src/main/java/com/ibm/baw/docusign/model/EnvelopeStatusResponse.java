package com.ibm.baw.docusign.model;

/**
 * Current state of a DocuSign envelope.
 * Plain Java — no framework annotations, no Lombok.
 *
 * <p>Possible {@code status} values:
 * {@code created}, {@code sent}, {@code delivered}, {@code signed},
 * {@code completed}, {@code declined}, {@code voided}.
 */
public class EnvelopeStatusResponse {

    private String envelopeId;
    private String status;
    private String statusChangedDateTime;
    private String emailSubject;
    private String sentDateTime;
    private String completedDateTime;
    private String expirationDateTime;
    private String senderName;
    private String senderEmail;

    public EnvelopeStatusResponse() {}

    public String getEnvelopeId()                       { return envelopeId; }
    public void   setEnvelopeId(String v)               { this.envelopeId = v; }

    public String getStatus()                           { return status; }
    public void   setStatus(String v)                   { this.status = v; }

    public String getStatusChangedDateTime()            { return statusChangedDateTime; }
    public void   setStatusChangedDateTime(String v)    { this.statusChangedDateTime = v; }

    public String getEmailSubject()                     { return emailSubject; }
    public void   setEmailSubject(String v)             { this.emailSubject = v; }

    public String getSentDateTime()                     { return sentDateTime; }
    public void   setSentDateTime(String v)             { this.sentDateTime = v; }

    public String getCompletedDateTime()                { return completedDateTime; }
    public void   setCompletedDateTime(String v)        { this.completedDateTime = v; }

    /** ISO-8601 expiry timestamp. */
    public String getExpirationDateTime()               { return expirationDateTime; }
    public void   setExpirationDateTime(String v)       { this.expirationDateTime = v; }

    public String getSenderName()                       { return senderName; }
    public void   setSenderName(String v)               { this.senderName = v; }

    public String getSenderEmail()                      { return senderEmail; }
    public void   setSenderEmail(String v)              { this.senderEmail = v; }
}
