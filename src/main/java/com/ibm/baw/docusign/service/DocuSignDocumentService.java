package com.ibm.baw.docusign.service;

import com.ibm.baw.docusign.exception.DocuSignException;
import com.ibm.baw.docusign.model.SignedDocumentResponse;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Base64;
import java.util.logging.Logger;

/**
 * Downloads a signed document (or all documents combined) from a DocuSign envelope
 * via the eSign REST API v2.1.
 *
 * <h3>DocuSign document endpoint</h3>
 * <pre>
 *   GET /v2.1/accounts/{accountId}/envelopes/{envelopeId}/documents/{documentId}
 * </pre>
 *
 * <p>Use {@code documentId = "combined"} to receive all documents in the envelope
 * merged into a single PDF.  Use the numeric document ID (e.g. {@code "1"}) to
 * download a specific document.
 *
 * <p>Zero external dependencies — uses only {@code java.net.HttpURLConnection}.
 */
public class DocuSignDocumentService {

    private static final Logger log = Logger.getLogger(DocuSignDocumentService.class.getName());

    private static final int TIMEOUT_MS = 60_000;   // 60 s — documents can be large

    /**
     * Downloads a signed document from a DocuSign envelope.
     *
     * @param accessToken Bearer token from {@link DocuSignAuthService#authenticate}.
     * @param accountId   DocuSign account ID from the auth response.
     * @param baseUri     DocuSign REST API base URI from the auth response
     *                    (e.g. {@code https://na4.docusign.net/restapi}).
     * @param envelopeId  Envelope ID whose document is to be retrieved.
     * @param documentId  Document ID within the envelope, or {@code "combined"} to download
     *                    all documents merged into one PDF.
     * @param documentName Human-readable name stored in the response (for the caller's use
     *                    when saving to disk); does not affect the API call.
     * @return {@link SignedDocumentResponse} containing the raw document bytes and metadata.
     * @throws DocuSignException if the envelope status is not yet {@code completed},
     *                           or on any HTTP / I/O failure.
     */
    public SignedDocumentResponse getSignedDocument(
            String accessToken,
            String accountId,
            String baseUri,
            String envelopeId,
            String documentId,
            String documentName) {

        validateNotBlank(accessToken,  "accessToken");
        validateNotBlank(accountId,    "accountId");
        validateNotBlank(baseUri,      "baseUri");
        validateNotBlank(envelopeId,   "envelopeId");
        validateNotBlank(documentId,   "documentId");

        // Default document name when caller does not supply one
        if (documentName == null || documentName.trim().isEmpty()) {
            documentName = "combined".equals(documentId)
                    ? "envelope-" + envelopeId + "-combined.pdf"
                    : "envelope-" + envelopeId + "-doc-" + documentId + ".pdf";
        }

        String url = baseUri + "/v2.1/accounts/" + accountId
                + "/envelopes/" + envelopeId
                + "/documents/" + documentId;

        log.fine("Downloading document: envelopeId=" + envelopeId
                + ", documentId=" + documentId + ", url=" + url);

        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(TIMEOUT_MS);
            conn.setReadTimeout(TIMEOUT_MS);
            conn.setRequestProperty("Authorization", "Bearer " + accessToken);
            conn.setRequestProperty("Accept", "application/pdf");

            int httpStatus = conn.getResponseCode();
            if (httpStatus < 200 || httpStatus >= 300) {
                // Read error body for diagnostics
                String errorBody = "";
                try (InputStream es = conn.getErrorStream()) {
                    if (es != null) errorBody = new String(readAllBytes(es), "UTF-8");
                }
                throw new DocuSignException("DOCUMENT_HTTP_ERROR", httpStatus,
                        "DocuSign returned HTTP " + httpStatus + " downloading document"
                                + " envelopeId=" + envelopeId
                                + " documentId=" + documentId
                                + ". Body: " + errorBody, null);
            }

            // Read content-type so the caller knows the MIME type
            String contentType = conn.getContentType();
            if (contentType == null) contentType = "application/pdf";
            // Strip charset suffix if present: "application/pdf; charset=utf-8" → "application/pdf"
            int semiColon = contentType.indexOf(';');
            if (semiColon > 0) contentType = contentType.substring(0, semiColon).trim();

            byte[] bytes;
            try (InputStream is = conn.getInputStream()) {
                bytes = readAllBytes(is);
            }

            log.info("Document downloaded: envelopeId=" + envelopeId
                    + ", documentId=" + documentId
                    + ", size=" + bytes.length + " bytes"
                    + ", mimeType=" + contentType);

            return new SignedDocumentResponse(
                    envelopeId, documentId, documentName, contentType, bytes);

        } catch (DocuSignException e) {
            throw e;
        } catch (IOException e) {
            throw new DocuSignException("DOCUMENT_IO_ERROR",
                    "I/O error downloading document from envelopeId=" + envelopeId
                            + ": " + e.getMessage(), e);
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /**
     * Convenience overload that downloads the {@code "combined"} PDF
     * (all documents in the envelope merged into one).
     *
     * @param accessToken Bearer token.
     * @param accountId   Account ID.
     * @param baseUri     REST API base URI.
     * @param envelopeId  Envelope ID.
     * @return {@link SignedDocumentResponse} with the combined PDF bytes.
     */
    public SignedDocumentResponse getCombinedDocument(
            String accessToken,
            String accountId,
            String baseUri,
            String envelopeId) {

        return getSignedDocument(accessToken, accountId, baseUri, envelopeId, "combined", null);
    }

    /**
     * BAW-compatible overload — downloads the combined signed PDF and returns it
     * as a Base64-encoded {@code String}.
     *
     * <p>Unlike {@link #getCombinedDocument}, this method returns a plain
     * {@code java.lang.String}, which BAW can store directly in a String process
     * variable without any inline JavaScript conversion.
     *
     * <h3>BAW Java Integration output mapping</h3>
     * <pre>
     *   tw.local.documentBase64 = outputObject;   // that's all — no Base64 script needed
     * </pre>
     *
     * @param accessToken Bearer token from {@link DocuSignAuthService#authenticate}.
     * @param accountId   DocuSign account ID from the auth response.
     * @param baseUri     DocuSign REST API base URI from the auth response
     *                    (e.g. {@code https://na4.docusign.net/restapi}).
     * @param envelopeId  Envelope ID whose combined document is to be retrieved.
     * @return Base64-encoded string of the combined PDF bytes.
     * @throws DocuSignException if the download fails.
     */
    public String getCombinedDocumentAsBase64(
            String accessToken,
            String accountId,
            String baseUri,
            String envelopeId) {

        SignedDocumentResponse response =
                getSignedDocument(accessToken, accountId, baseUri, envelopeId, "combined", null);
        return Base64.getEncoder().encodeToString(response.getDocumentBytes());
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    /** Reads all bytes from an InputStream without requiring Java 9+ {@code readAllBytes()}. */
    private static byte[] readAllBytes(InputStream is) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] chunk = new byte[8192];
        int read;
        while ((read = is.read(chunk)) != -1) {
            buffer.write(chunk, 0, read);
        }
        return buffer.toByteArray();
    }

    private void validateNotBlank(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new DocuSignException("INVALID_PARAM", fieldName + " must not be blank");
        }
    }
}
