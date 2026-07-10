package com.ibm.baw.docusign.service;

import com.ibm.baw.docusign.exception.DocuSignException;
import com.ibm.baw.docusign.internal.DocuSignHttpClient;
import com.ibm.baw.docusign.internal.JsonUtil;
import com.ibm.baw.docusign.internal.StringParser;
import com.ibm.baw.docusign.model.DocumentInfo;
import com.ibm.baw.docusign.model.RecipientInfo;
import com.ibm.baw.docusign.model.SendEnvelopeRequest;
import com.ibm.baw.docusign.model.SendEnvelopeResponse;

import java.util.List;
import java.util.logging.Logger;

/**
 * Sends a DocuSign envelope containing one or more documents to one or more
 * signer recipients via the DocuSign eSign REST API v2.1.
 *
 * <p>Zero external dependencies — uses only {@code java.net.HttpURLConnection}
 * and hand-built JSON strings.
 *
 * <p>All parameters are passed as method arguments — no hardcoded values,
 * no configuration files required.
 */
public class DocuSignEnvelopeService {

    private static final Logger log = Logger.getLogger(DocuSignEnvelopeService.class.getName());

    /**
     * Creates and sends (or drafts) a DocuSign envelope.
     *
     * @param accessToken  Bearer token from {@link DocuSignAuthService#authenticate}.
     * @param accountId    DocuSign account ID from the auth response.
     * @param baseUri      DocuSign REST API base URI from the auth response
     *                     (e.g. {@code https://na4.docusign.net/restapi}).
     * @param emailSubject Subject line of the DocuSign notification email.
     * @param status       {@code "sent"} to dispatch immediately;
     *                     {@code "created"} to save as draft.
     * @param documents    One or more {@link DocumentInfo} objects.
     *                     Each document content must be Base64-encoded.
     * @param recipients   One or more {@link RecipientInfo} objects.
     * @return {@link SendEnvelopeResponse} containing the new envelope ID and status.
     * @throws DocuSignException on any API or validation failure.
     */
    public SendEnvelopeResponse sendEnvelope(
            String accessToken,
            String accountId,
            String baseUri,
            String emailSubject,
            String status,
            List<DocumentInfo>  documents,
            List<RecipientInfo> recipients) {

        validateNotBlank(accessToken,  "accessToken");
        validateNotBlank(accountId,    "accountId");
        validateNotBlank(baseUri,      "baseUri");
        validateNotBlank(emailSubject, "emailSubject");
        validateNotBlank(status,       "status");
        validateNotEmpty(documents,    "documents");
        validateNotEmpty(recipients,   "recipients");

        log.fine("Sending envelope to " + recipients.size() + " recipient(s), "
                + documents.size() + " document(s), accountId=" + accountId);

        String url  = baseUri + "/v2.1/accounts/" + accountId + "/envelopes";
        String body = buildEnvelopeJson(emailSubject, status, documents, recipients);

        String responseJson = DocuSignHttpClient.postJson(url, body, accessToken);

        String envelopeId      = JsonUtil.getString(responseJson, "envelopeId");
        String envelopeStatus  = JsonUtil.getString(responseJson, "status");
        String statusDateTime  = JsonUtil.getString(responseJson, "statusDateTime");
        String uri             = JsonUtil.getString(responseJson, "uri");

        if (envelopeId == null || envelopeId.isEmpty()) {
            throw new DocuSignException("ENVELOPE_NO_ID",
                    "DocuSign response did not contain envelopeId. Response: " + responseJson);
        }

        log.info("Envelope created: envelopeId=" + envelopeId + ", status=" + envelopeStatus);

        return new SendEnvelopeResponse(envelopeId, envelopeStatus, statusDateTime, uri);
    }

    /**
     * BAW-compatible flat-string overload — all parameters are primitive {@code String}
     * so BAW's Java Integration service UI can bind process variables directly without
     * any {@code List<>} or complex-type mapping.
     *
     * <p>Sends an envelope with a <strong>single document</strong> to a
     * <strong>single recipient</strong>.
     *
     * <h3>BAW process variable mapping</h3>
     * <pre>
     *   accessToken    → tw.local.accessToken      (String)
     *   accountId      → tw.local.accountId        (String)
     *   baseUri        → tw.local.baseUri           (String)
     *   emailSubject   → tw.local.emailSubject      (String)
     *   status         → "sent" or "created"        (String)
     *   documentBase64 → tw.local.documentBase64    (String) – Base64-encoded file bytes
     *   fileName       → "Contract.pdf"             (String) – name AND extension together
     *   signerName     → tw.local.signerName        (String)
     *   signerEmail    → tw.local.signerEmail       (String)
     * </pre>
     *
     * @param accessToken    Bearer token from {@link DocuSignAuthService#authenticate}.
     * @param accountId      DocuSign account ID from the auth response.
     * @param baseUri        DocuSign REST API base URI from the auth response.
     * @param emailSubject   Subject line of the notification email.
     * @param status         {@code "sent"} to dispatch immediately;
     *                       {@code "created"} to save as draft.
     * @param documentBase64 Base64-encoded bytes of the document to send.
     * @param fileName       File name including extension, e.g. {@code "Contract.pdf"}.
     *                       The extension is parsed from the last {@code .} in the name.
     * @param signerName     Full name of the signer.
     * @param signerEmail    Email address of the signer.
     * @return {@link SendEnvelopeResponse} with the new envelope ID and status.
     * @throws DocuSignException on any API or validation failure.
     */
    public SendEnvelopeResponse sendEnvelope(
            String accessToken,
            String accountId,
            String baseUri,
            String emailSubject,
            String status,
            String documentBase64,
            String fileName,
            String signerName,
            String signerEmail) {

        validateNotBlank(accessToken,    "accessToken");
        validateNotBlank(accountId,      "accountId");
        validateNotBlank(baseUri,        "baseUri");
        validateNotBlank(emailSubject,   "emailSubject");
        validateNotBlank(status,         "status");
        validateNotBlank(documentBase64, "documentBase64");
        validateNotBlank(fileName,       "fileName");
        validateNotBlank(signerName,     "signerName");
        validateNotBlank(signerEmail,    "signerEmail");

        // Derive the file extension from fileName (e.g. "Contract.pdf" → "pdf")
        String trimmedName = fileName.trim();
        int dotIdx = trimmedName.lastIndexOf('.');
        String fileExtension = (dotIdx >= 0 && dotIdx < trimmedName.length() - 1)
                ? trimmedName.substring(dotIdx + 1)
                : "pdf";   // default to pdf if no extension found

        DocumentInfo document = new DocumentInfo();
        document.setDocumentId("1");
        document.setDocumentName(trimmedName);
        document.setFileExtension(fileExtension);
        document.setDocumentBase64(documentBase64.trim());

        RecipientInfo recipient = new RecipientInfo();
        recipient.setRecipientId("1");
        recipient.setRoutingOrder("1");
        recipient.setName(signerName.trim());
        recipient.setEmail(signerEmail.trim());

        return sendEnvelope(
                accessToken, accountId, baseUri,
                emailSubject, status,
                java.util.Collections.singletonList(document),
                java.util.Collections.singletonList(recipient));
    }

    /**
     * Convenience overload accepting a fully populated {@link SendEnvelopeRequest} object.
     *
     * @param request populated request object; must not be {@code null}.
     * @return {@link SendEnvelopeResponse}
     * @throws DocuSignException on any failure.
     */
    public SendEnvelopeResponse sendEnvelope(SendEnvelopeRequest request) {
        if (request == null) {
            throw new DocuSignException("INVALID_REQUEST", "SendEnvelopeRequest must not be null");
        }
        return sendEnvelope(
                request.getAccessToken(),
                request.getAccountId(),
                request.getBaseUri(),
                request.getEmailSubject(),
                request.getStatus(),
                request.getDocuments(),
                request.getRecipients());
    }

    // ── JSON construction ─────────────────────────────────────────────────────

    /**
     * Builds the full envelope definition JSON for the DocuSign REST API.
     * Hand-crafted to avoid any JSON library dependency.
     */
    private String buildEnvelopeJson(
            String emailSubject,
            String status,
            List<DocumentInfo>  documents,
            List<RecipientInfo> recipients) {

        StringBuilder sb = new StringBuilder();
        sb.append('{');

        // emailSubject
        sb.append("\"emailSubject\":\"").append(escJson(emailSubject)).append("\",");

        // status
        sb.append("\"status\":\"").append(escJson(status)).append("\",");

        // documents array
        sb.append("\"documents\":[");
        for (int i = 0; i < documents.size(); i++) {
            DocumentInfo d = documents.get(i);
            validateNotBlank(d.getDocumentBase64(), "documentBase64");
            validateNotBlank(d.getDocumentName(),   "documentName");
            validateNotBlank(d.getFileExtension(),  "fileExtension");
            validateNotBlank(d.getDocumentId(),     "documentId");

            if (i > 0) sb.append(',');
            sb.append('{');
            sb.append("\"documentBase64\":\"").append(d.getDocumentBase64()).append("\",");
            sb.append("\"name\":\"").append(escJson(d.getDocumentName())).append("\",");
            sb.append("\"fileExtension\":\"").append(escJson(d.getFileExtension())).append("\",");
            sb.append("\"documentId\":\"").append(escJson(d.getDocumentId())).append("\"");
            sb.append('}');
        }
        sb.append("],");

        // recipients.signers array — includes a default "Sign Here" tab
        // anchored to /sn1/ so no pixel-coordinate knowledge is needed.
        String firstDocId = documents.get(0).getDocumentId();
        sb.append("\"recipients\":{\"signers\":[");
        for (int i = 0; i < recipients.size(); i++) {
            RecipientInfo r = recipients.get(i);
            validateNotBlank(r.getEmail(),       "recipient.email");
            validateNotBlank(r.getName(),        "recipient.name");
            validateNotBlank(r.getRecipientId(), "recipient.recipientId");

            if (i > 0) sb.append(',');
            sb.append('{');
            sb.append("\"email\":\"").append(escJson(r.getEmail())).append("\",");
            sb.append("\"name\":\"").append(escJson(r.getName())).append("\",");
            sb.append("\"recipientId\":\"").append(escJson(r.getRecipientId())).append("\",");
            sb.append("\"routingOrder\":\"").append(escJson(r.getRoutingOrder())).append("\",");
            // Sign-here tab anchored to "/sn1/" text in the document
            sb.append("\"tabs\":{\"signHereTabs\":[{");
            sb.append("\"anchorString\":\"/sn1/\",");
            sb.append("\"anchorUnits\":\"pixels\",");
            sb.append("\"anchorXOffset\":\"20\",");
            sb.append("\"anchorYOffset\":\"10\",");
            sb.append("\"documentId\":\"").append(escJson(firstDocId)).append("\",");
            sb.append("\"pageNumber\":\"1\"");
            sb.append("}]}");
            sb.append('}');
        }
        sb.append("]}");   // end signers array and recipients object

        sb.append('}');    // end envelope definition
        return sb.toString();
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    /** Escapes the minimum set of characters required inside a JSON string value. */
    private String escJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }

    private void validateNotBlank(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new DocuSignException("INVALID_PARAM", fieldName + " must not be blank");
        }
    }

    private <T> void validateNotEmpty(List<T> list, String fieldName) {
        if (list == null || list.isEmpty()) {
            throw new DocuSignException("INVALID_PARAM", fieldName + " must not be empty");
        }
    }
}
