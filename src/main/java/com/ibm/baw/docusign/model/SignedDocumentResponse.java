package com.ibm.baw.docusign.model;

/**
 * The signed document bytes retrieved from a completed DocuSign envelope.
 * Plain Java — no framework annotations, no Lombok.
 */
public class SignedDocumentResponse {

    private String envelopeId;
    private String documentId;
    private String documentName;
    private String mimeType;
    /** Raw PDF bytes of the signed document. */
    private byte[] documentBytes;

    public SignedDocumentResponse() {}

    public SignedDocumentResponse(String envelopeId, String documentId,
                                  String documentName, String mimeType,
                                  byte[] documentBytes) {
        this.envelopeId    = envelopeId;
        this.documentId    = documentId;
        this.documentName  = documentName;
        this.mimeType      = mimeType;
        this.documentBytes = documentBytes;
    }

    /** Envelope the document was retrieved from. */
    public String getEnvelopeId()                { return envelopeId; }
    public void   setEnvelopeId(String v)        { this.envelopeId = v; }

    /**
     * Document ID within the envelope.
     * Use {@code "combined"} to retrieve all documents merged into one PDF.
     */
    public String getDocumentId()                { return documentId; }
    public void   setDocumentId(String v)        { this.documentId = v; }

    /** Original document name. */
    public String getDocumentName()              { return documentName; }
    public void   setDocumentName(String v)      { this.documentName = v; }

    /** MIME type returned by DocuSign, typically {@code application/pdf}. */
    public String getMimeType()                  { return mimeType; }
    public void   setMimeType(String v)          { this.mimeType = v; }

    /** Raw bytes of the downloaded document. Save directly to a file or pass to a stream. */
    public byte[] getDocumentBytes()             { return documentBytes; }
    public void   setDocumentBytes(byte[] v)     { this.documentBytes = v; }

    /** Convenience: size of the downloaded document in bytes. */
    public int    getDocumentSize()              { return documentBytes != null ? documentBytes.length : 0; }
}
