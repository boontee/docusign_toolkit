package com.ibm.baw.docusign.internal;

import com.ibm.baw.docusign.exception.DocuSignException;
import com.ibm.baw.docusign.model.DocumentInfo;
import com.ibm.baw.docusign.model.RecipientInfo;

import java.util.ArrayList;
import java.util.List;

/**
 * Parses the pipe/semicolon-delimited string format used by the BAW-compatible
 * flat-parameter API methods.
 *
 * <h2>Document string format</h2>
 * One document per entry, fields separated by {@code |}, multiple documents
 * separated by {@code ;;}.
 * <pre>
 *   documentName|fileExtension|documentId|documentBase64
 * </pre>
 * Example (single document):
 * <pre>
 *   Contract.pdf|pdf|1|JVBERi0xLjQK...
 * </pre>
 * Example (two documents):
 * <pre>
 *   Contract.pdf|pdf|1|JVBERi0xLjQK...;;Appendix.pdf|pdf|2|JVBERi0yLjAK...
 * </pre>
 *
 * <h2>Recipient string format</h2>
 * One recipient per entry, fields separated by {@code |}, multiple recipients
 * separated by {@code ;;}.
 * <pre>
 *   name|email|recipientId|routingOrder
 * </pre>
 * Example (single recipient):
 * <pre>
 *   John Smith|john@example.com|1|1
 * </pre>
 * Example (two recipients, sequential signing):
 * <pre>
 *   John Smith|john@example.com|1|1;;Jane Doe|jane@example.com|2|2
 * </pre>
 */
public final class StringParser {

    /** Separator between multiple documents or recipients. */
    public static final String ENTRY_SEP  = ";;";

    /** Separator between fields within a single document or recipient. */
    public static final String FIELD_SEP  = "|";

    private StringParser() {}

    /**
     * Parses a pipe/semicolon-delimited document string into a list of
     * {@link DocumentInfo} objects.
     *
     * @param documentsStr formatted document string (see class Javadoc).
     * @return non-empty list of {@link DocumentInfo}.
     * @throws DocuSignException if the string is blank or any entry is malformed.
     */
    public static List<DocumentInfo> parseDocuments(String documentsStr) {
        if (documentsStr == null || documentsStr.trim().isEmpty()) {
            throw new DocuSignException("INVALID_PARAM",
                    "documentsStr must not be blank. "
                    + "Format: documentName|fileExtension|documentId|documentBase64"
                    + " (multiple entries separated by ;;)");
        }

        String[] entries = documentsStr.split(";;");
        List<DocumentInfo> result = new ArrayList<>();

        for (int i = 0; i < entries.length; i++) {
            String entry = entries[i].trim();
            if (entry.isEmpty()) continue;

            String[] fields = entry.split("\\|", -1);
            if (fields.length < 4) {
                throw new DocuSignException("INVALID_PARAM",
                        "Document entry [" + (i + 1) + "] must have 4 fields "
                        + "(documentName|fileExtension|documentId|documentBase64) "
                        + "but found " + fields.length + " in: \"" + entry + "\"");
            }

            String name     = fields[0].trim();
            String ext      = fields[1].trim();
            String docId    = fields[2].trim();
            String base64   = fields[3].trim();

            if (name.isEmpty())   throw new DocuSignException("INVALID_PARAM",
                    "documentName is blank in document entry " + (i + 1));
            if (ext.isEmpty())    throw new DocuSignException("INVALID_PARAM",
                    "fileExtension is blank in document entry " + (i + 1));
            if (docId.isEmpty())  throw new DocuSignException("INVALID_PARAM",
                    "documentId is blank in document entry " + (i + 1));
            if (base64.isEmpty()) throw new DocuSignException("INVALID_PARAM",
                    "documentBase64 is blank in document entry " + (i + 1));

            DocumentInfo doc = new DocumentInfo();
            doc.setDocumentName(name);
            doc.setFileExtension(ext);
            doc.setDocumentId(docId);
            doc.setDocumentBase64(base64);
            result.add(doc);
        }

        if (result.isEmpty()) {
            throw new DocuSignException("INVALID_PARAM",
                    "documentsStr contained no valid document entries.");
        }
        return result;
    }

    /**
     * Parses a pipe/semicolon-delimited recipient string into a list of
     * {@link RecipientInfo} objects.
     *
     * @param recipientsStr formatted recipient string (see class Javadoc).
     * @return non-empty list of {@link RecipientInfo}.
     * @throws DocuSignException if the string is blank or any entry is malformed.
     */
    public static List<RecipientInfo> parseRecipients(String recipientsStr) {
        if (recipientsStr == null || recipientsStr.trim().isEmpty()) {
            throw new DocuSignException("INVALID_PARAM",
                    "recipientsStr must not be blank. "
                    + "Format: name|email|recipientId|routingOrder"
                    + " (multiple entries separated by ;;)");
        }

        String[] entries = recipientsStr.split(";;");
        List<RecipientInfo> result = new ArrayList<>();

        for (int i = 0; i < entries.length; i++) {
            String entry = entries[i].trim();
            if (entry.isEmpty()) continue;

            String[] fields = entry.split("\\|", -1);
            if (fields.length < 2) {
                throw new DocuSignException("INVALID_PARAM",
                        "Recipient entry [" + (i + 1) + "] must have at least 2 fields "
                        + "(name|email[|recipientId[|routingOrder]]) "
                        + "but found " + fields.length + " in: \"" + entry + "\"");
            }

            String name         = fields[0].trim();
            String email        = fields[1].trim();
            String recipientId  = fields.length > 2 && !fields[2].trim().isEmpty()
                                  ? fields[2].trim() : String.valueOf(i + 1);
            String routingOrder = fields.length > 3 && !fields[3].trim().isEmpty()
                                  ? fields[3].trim() : String.valueOf(i + 1);

            if (name.isEmpty())  throw new DocuSignException("INVALID_PARAM",
                    "name is blank in recipient entry " + (i + 1));
            if (email.isEmpty()) throw new DocuSignException("INVALID_PARAM",
                    "email is blank in recipient entry " + (i + 1));

            RecipientInfo r = new RecipientInfo();
            r.setName(name);
            r.setEmail(email);
            r.setRecipientId(recipientId);
            r.setRoutingOrder(routingOrder);
            result.add(r);
        }

        if (result.isEmpty()) {
            throw new DocuSignException("INVALID_PARAM",
                    "recipientsStr contained no valid recipient entries.");
        }
        return result;
    }
}
