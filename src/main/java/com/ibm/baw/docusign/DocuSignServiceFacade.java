package com.ibm.baw.docusign;

import com.ibm.baw.docusign.exception.DocuSignException;
import com.ibm.baw.docusign.model.AuthResponse;
import com.ibm.baw.docusign.model.EnvelopeStatusResponse;
import com.ibm.baw.docusign.model.SendEnvelopeResponse;
import com.ibm.baw.docusign.result.AuthResult;
import com.ibm.baw.docusign.result.EnvelopeStatusResult;
import com.ibm.baw.docusign.result.SendEnvelopeResult;
import com.ibm.baw.docusign.result.SignedDocumentResult;
import com.ibm.baw.docusign.service.DocuSignService;

/**
 * Static facade over {@link DocuSignService} designed for direct use from
 * IBM BAW Java Integration Services.
 *
 * <h2>Why static methods?</h2>
 * BAW Java Integration Services (JIS) invoke a single static or instance method on a
 * named class. Static methods require no constructor binding in the JIS configuration
 * and are the simplest integration point.
 *
 * <h2>Return types</h2>
 * Each method returns a flat result POJO from the
 * {@code com.ibm.baw.docusign.result} package.  BAW maps any Java object returned
 * from a JIS to the {@code ANY} process variable type, whose getters are callable
 * directly in BAW output-mapping scripts:
 *
 * <pre>
 *   var r = outputObject;          // r is the result POJO
 *   if (r.isSuccess()) {
 *     tw.local.accessToken = r.getAccessToken();
 *   } else {
 *     tw.local.authError   = r.getErrorCode() + ": " + r.getErrorMessage();
 *   }
 * </pre>
 *
 * <h2>BAW output-mapping scripts</h2>
 *
 * <h3>authenticate → {@link AuthResult}</h3>
 * <pre>
 *   var r = outputObject;
 *   if (r.isSuccess()) {
 *     tw.local.accessToken = r.getAccessToken();
 *     tw.local.tokenType   = r.getTokenType();
 *     tw.local.expiresIn   = "" + r.getExpiresIn();
 *     tw.local.accountId   = r.getAccountId();
 *     tw.local.baseUri     = r.getBaseUri();
 *   } else {
 *     tw.local.authError   = r.getErrorCode() + ": " + r.getErrorMessage();
 *   }
 * </pre>
 *
 * <h3>sendEnvelope → {@link SendEnvelopeResult}</h3>
 * <pre>
 *   var r = outputObject;
 *   if (r.isSuccess()) {
 *     tw.local.envelopeId     = r.getEnvelopeId();
 *     tw.local.status         = r.getStatus();
 *     tw.local.statusDateTime = r.getStatusDateTime();
 *     tw.local.envelopeUri    = r.getUri();
 *   } else {
 *     tw.local.envelopeError  = r.getErrorCode() + ": " + r.getErrorMessage();
 *   }
 * </pre>
 *
 * <h3>getEnvelopeStatus → {@link EnvelopeStatusResult}</h3>
 * <pre>
 *   var r = outputObject;
 *   if (r.isSuccess()) {
 *     tw.local.status                = r.getStatus();
 *     tw.local.completedDateTime     = r.getCompletedDateTime();
 *     tw.local.statusChangedDateTime = r.getStatusChangedDateTime();
 *     tw.local.emailSubject          = r.getEmailSubject();
 *     tw.local.senderName            = r.getSenderName();
 *     tw.local.senderEmail           = r.getSenderEmail();
 *   } else {
 *     tw.local.statusError = r.getErrorCode() + ": " + r.getErrorMessage();
 *   }
 * </pre>
 *
 * <h3>getSignedDocument → {@link SignedDocumentResult}</h3>
 * <pre>
 *   var r = outputObject;
 *   if (r.isSuccess()) {
 *     tw.local.documentBase64 = r.getDocumentBase64();
 *     tw.local.documentName   = r.getDocumentName();
 *     tw.local.mimeType       = r.getMimeType();
 *   } else {
 *     tw.local.docError = r.getErrorCode() + ": " + r.getErrorMessage();
 *   }
 * </pre>
 *
 * <h2>Thread safety</h2>
 * All methods are stateless and thread-safe. A new {@link DocuSignService} instance
 * is created per call — no shared state.
 *
 * <h2>JDK compatibility</h2>
 * Compiled with {@code -source 8 -target 8}. Runs on IBM J9 (traditional WAS)
 * and OpenJ9/HotSpot (CP4BA containers).
 */
public final class DocuSignServiceFacade {

    private static final DocuSignService SERVICE = new DocuSignService();

    private DocuSignServiceFacade() {}

    // ═══════════════════════════════════════════════════════════════════════════
    // 1.  JWT Authentication
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Authenticates with DocuSign using the JWT User Token Grant.
     *
     * <p><strong>BAW JIS method binding</strong>
     * <pre>
     *   Class      : com.ibm.baw.docusign.DocuSignServiceFacade
     *   Method     : authenticate
     *   Param types: String,String,String,String,long,String
     *   Return type: com.ibm.baw.docusign.result.AuthResult
     * </pre>
     *
     * @param integrationKey   DocuSign Integration Key (OAuth Client ID).
     * @param userId           DocuSign user GUID to impersonate.
     * @param privateKeyPem    RSA private key PEM (PKCS#1 or PKCS#8 both accepted).
     * @param oAuthBasePath    {@code account-d.docusign.com} (sandbox) or
     *                         {@code account.docusign.com} (production).
     * @param expiresInSeconds Token lifetime in seconds (max 3600).
     * @param scopes           Space-separated OAuth scopes,
     *                         e.g. {@code "signature impersonation"}.
     * @return {@link AuthResult} — call {@code isSuccess()} then getters. Never null, never throws.
     */
    public static AuthResult authenticate(
            String integrationKey,
            String userId,
            String privateKeyPem,
            String oAuthBasePath,
            long   expiresInSeconds,
            String scopes) {

        if (isBlank(integrationKey)) return AuthResult.error("INVALID_PARAM", "integrationKey is required");
        if (isBlank(userId))         return AuthResult.error("INVALID_PARAM", "userId is required");
        if (isBlank(privateKeyPem))  return AuthResult.error("INVALID_PARAM", "privateKeyPem is required");
        if (isBlank(oAuthBasePath))  return AuthResult.error("INVALID_PARAM", "oAuthBasePath is required");

        try {
            AuthResponse r = SERVICE.authenticate(
                    integrationKey, userId, privateKeyPem,
                    oAuthBasePath, expiresInSeconds,
                    isBlank(scopes) ? "signature impersonation" : scopes);
            return AuthResult.ok(
                    r.getAccessToken(),
                    safe(r.getTokenType()),
                    r.getExpiresIn(),
                    r.getAccountId(),
                    r.getBaseUri());
        } catch (DocuSignException e) {
            return AuthResult.error(e.getErrorCode(), e.getMessage());
        } catch (Exception e) {
            return AuthResult.error("AUTH_ERROR", e.getMessage());
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // 2.  Send Envelope
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Creates and sends a DocuSign envelope with one document to one signer.
     *
     * <p><strong>BAW JIS method binding</strong>
     * <pre>
     *   Class      : com.ibm.baw.docusign.DocuSignServiceFacade
     *   Method     : sendEnvelope
     *   Param types: String,String,String,String,String,String,String,String,String
     *   Return type: com.ibm.baw.docusign.result.SendEnvelopeResult
     * </pre>
     *
     * @param accessToken    Bearer token from {@link #authenticate}.
     * @param accountId      DocuSign account ID from {@code AuthResult.getAccountId()}.
     * @param baseUri        REST API base URI from {@code AuthResult.getBaseUri()}.
     * @param emailSubject   Subject of the signing notification email.
     * @param status         {@code "sent"} to dispatch immediately;
     *                       {@code "created"} to save as draft.
     * @param documentBase64 Base64-encoded bytes of the document to sign.
     * @param fileName       File name with extension, e.g. {@code "Contract.pdf"}.
     * @param signerName     Full name of the signer.
     * @param signerEmail    Email address of the signer.
     * @return {@link SendEnvelopeResult} — call {@code isSuccess()} then getters. Never null, never throws.
     */
    public static SendEnvelopeResult sendEnvelope(
            String accessToken,
            String accountId,
            String baseUri,
            String emailSubject,
            String status,
            String documentBase64,
            String fileName,
            String signerName,
            String signerEmail) {

        if (isBlank(accessToken))    return SendEnvelopeResult.error("INVALID_PARAM", "accessToken is required");
        if (isBlank(accountId))      return SendEnvelopeResult.error("INVALID_PARAM", "accountId is required");
        if (isBlank(baseUri))        return SendEnvelopeResult.error("INVALID_PARAM", "baseUri is required");
        if (isBlank(documentBase64)) return SendEnvelopeResult.error("INVALID_PARAM", "documentBase64 is required");
        if (isBlank(fileName))       return SendEnvelopeResult.error("INVALID_PARAM", "fileName is required");
        if (isBlank(signerEmail))    return SendEnvelopeResult.error("INVALID_PARAM", "signerEmail is required");

        try {
            SendEnvelopeResponse r = SERVICE.sendEnvelope(
                    accessToken, accountId, baseUri,
                    emailSubject,
                    isBlank(status) ? "sent" : status,
                    documentBase64, fileName,
                    signerName, signerEmail);
            return SendEnvelopeResult.ok(
                    r.getEnvelopeId(),
                    safe(r.getStatus()),
                    safe(r.getStatusDateTime()),
                    safe(r.getUri()));
        } catch (DocuSignException e) {
            return SendEnvelopeResult.error(e.getErrorCode(), e.getMessage());
        } catch (Exception e) {
            return SendEnvelopeResult.error("ENVELOPE_ERROR", e.getMessage());
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // 3.  Get Envelope Status
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Returns the current status of a DocuSign envelope.
     *
     * <p><strong>BAW JIS method binding</strong>
     * <pre>
     *   Class      : com.ibm.baw.docusign.DocuSignServiceFacade
     *   Method     : getEnvelopeStatus
     *   Param types: String,String,String,String
     *   Return type: com.ibm.baw.docusign.result.EnvelopeStatusResult
     * </pre>
     *
     * @param accessToken Bearer token from {@link #authenticate}.
     * @param accountId   Account ID from {@code AuthResult.getAccountId()}.
     * @param baseUri     REST API base URI from {@code AuthResult.getBaseUri()}.
     * @param envelopeId  Envelope ID from {@code SendEnvelopeResult.getEnvelopeId()}.
     * @return {@link EnvelopeStatusResult} — call {@code isSuccess()} then getters. Never null, never throws.
     */
    public static EnvelopeStatusResult getEnvelopeStatus(
            String accessToken,
            String accountId,
            String baseUri,
            String envelopeId) {

        if (isBlank(accessToken)) return EnvelopeStatusResult.error("INVALID_PARAM", "accessToken is required");
        if (isBlank(accountId))   return EnvelopeStatusResult.error("INVALID_PARAM", "accountId is required");
        if (isBlank(baseUri))     return EnvelopeStatusResult.error("INVALID_PARAM", "baseUri is required");
        if (isBlank(envelopeId))  return EnvelopeStatusResult.error("INVALID_PARAM", "envelopeId is required");

        try {
            EnvelopeStatusResponse r = SERVICE.getEnvelopeStatus(
                    accessToken, accountId, baseUri, envelopeId);
            return EnvelopeStatusResult.ok(
                    safe(r.getEnvelopeId()),
                    safe(r.getStatus()),
                    safe(r.getStatusChangedDateTime()),
                    safe(r.getEmailSubject()),
                    safe(r.getSentDateTime()),
                    safe(r.getCompletedDateTime()),
                    safe(r.getExpirationDateTime()),
                    safe(r.getSenderName()),
                    safe(r.getSenderEmail()));
        } catch (DocuSignException e) {
            return EnvelopeStatusResult.error(e.getErrorCode(), e.getMessage());
        } catch (Exception e) {
            return EnvelopeStatusResult.error("STATUS_ERROR", e.getMessage());
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // 4.  Get Signed Document (Base64)
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Downloads all documents in the envelope as a single combined PDF and returns
     * the content Base64-encoded inside a {@link SignedDocumentResult}.
     * Only call after envelope status is {@code completed}.
     *
     * <p><strong>BAW JIS method binding</strong>
     * <pre>
     *   Class      : com.ibm.baw.docusign.DocuSignServiceFacade
     *   Method     : getSignedDocument
     *   Param types: String,String,String,String
     *   Return type: com.ibm.baw.docusign.result.SignedDocumentResult
     * </pre>
     *
     * @param accessToken Bearer token from {@link #authenticate}.
     * @param accountId   Account ID from {@code AuthResult.getAccountId()}.
     * @param baseUri     REST API base URI from {@code AuthResult.getBaseUri()}.
     * @param envelopeId  Envelope ID from {@code SendEnvelopeResult.getEnvelopeId()}.
     * @return {@link SignedDocumentResult} — call {@code isSuccess()} then {@code getDocumentBase64()}. Never null, never throws.
     */
    public static SignedDocumentResult getSignedDocument(
            String accessToken,
            String accountId,
            String baseUri,
            String envelopeId) {

        if (isBlank(accessToken)) return SignedDocumentResult.error("INVALID_PARAM", "accessToken is required");
        if (isBlank(accountId))   return SignedDocumentResult.error("INVALID_PARAM", "accountId is required");
        if (isBlank(baseUri))     return SignedDocumentResult.error("INVALID_PARAM", "baseUri is required");
        if (isBlank(envelopeId))  return SignedDocumentResult.error("INVALID_PARAM", "envelopeId is required");

        try {
            String base64Pdf = SERVICE.getCombinedDocumentAsBase64(
                    accessToken, accountId, baseUri, envelopeId);
            return SignedDocumentResult.ok(envelopeId, base64Pdf);
        } catch (DocuSignException e) {
            return SignedDocumentResult.error(e.getErrorCode(), e.getMessage());
        } catch (Exception e) {
            return SignedDocumentResult.error("DOCUMENT_ERROR", e.getMessage());
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // Helpers
    // ═══════════════════════════════════════════════════════════════════════════

    /** Returns {@code true} when {@code s} is null or consists only of whitespace. */
    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    /** Returns {@code ""} when {@code s} is {@code null}. */
    private static String safe(String s) {
        return s != null ? s : "";
    }
}
