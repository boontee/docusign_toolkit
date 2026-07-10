package com.ibm.baw.docusign.model;

/**
 * A document to be included in a DocuSign envelope.
 * Plain Java — no framework annotations, no Lombok.
 */
public class DocumentInfo {

    private String documentName;
    private String documentBase64;
    private String fileExtension;
    private String documentId = "1";

    public DocumentInfo() {}

    /** Human-readable document name shown in the DocuSign UI. */
    public String getDocumentName()             { return documentName; }
    public void   setDocumentName(String v)     { this.documentName = v; }

    /**
     * Base64-encoded document content.
     * The caller must encode the raw bytes before setting this value.
     */
    public String getDocumentBase64()           { return documentBase64; }
    public void   setDocumentBase64(String v)   { this.documentBase64 = v; }

    /**
     * File extension without the dot, e.g. {@code pdf} or {@code docx}.
     * DocuSign uses this to determine rendering and signing behaviour.
     */
    public String getFileExtension()            { return fileExtension; }
    public void   setFileExtension(String v)    { this.fileExtension = v; }

    /** Client-side document identifier — must be unique within the envelope. */
    public String getDocumentId()               { return documentId; }
    public void   setDocumentId(String v)       { this.documentId = v; }
}
