package com.ibm.baw.docusign.service;

import com.ibm.baw.docusign.model.AuthRequest;
import com.ibm.baw.docusign.model.AuthResponse;
import com.ibm.baw.docusign.model.DocumentInfo;
import com.ibm.baw.docusign.model.EnvelopeStatusRequest;
import com.ibm.baw.docusign.model.EnvelopeStatusResponse;
import com.ibm.baw.docusign.model.RecipientInfo;
import com.ibm.baw.docusign.model.SendEnvelopeRequest;
import com.ibm.baw.docusign.model.SendEnvelopeResponse;
import com.ibm.baw.docusign.model.SignedDocumentResponse;

import java.util.List;

/**
 * Single-entry-point facade for all DocuSign operations.
 *
 * <p><strong>This is the only class BAW toolkit Java integrations need to import.</strong>
 * It delegates to three focused service classes internally.
 *
 * <h2>Typical BAW workflow</h2>
 * <ol>
 *   <li>Call {@link #authenticate} to obtain an access token, account ID, and base URI.</li>
 *   <li>Call {@link #sendEnvelope} with the auth results to dispatch the envelope.</li>
 *   <li>Call {@link #getEnvelopeStatus} in a polling or timer step to track signing progress.</li>
 * </ol>
 *
 * <h2>Zero dependencies</h2>
 * Uses only {@code java.security}, {@code java.net}, and {@code java.util.logging}
 * from the JDK. No third-party JAR required on the classpath.
 *
 * <h2>Deployment compatibility</h2>
 * <ul>
 *   <li><strong>Traditional BAW (on-prem WAS)</strong>: import {@code docusign-integration-service-1.0.0.jar}
 *       into the BAW toolkit's JAR list. No other JARs needed.</li>
 *   <li><strong>Container / CP4BA</strong>: same JAR, same import. No classpath additions.</li>
 * </ul>
 *
 * <h2>Thread safety</h2>
 * Stateless — a single instance may be shared across BAW service-flow threads.
 */
public class DocuSignService {

    private final DocuSignAuthService     authService;
    private final DocuSignEnvelopeService envelopeService;
    private final DocuSignStatusService   statusService;
    private final DocuSignDocumentService documentService;

    /**
     * Default constructor — creates stateless service delegates.
     * Use this from BAW Java Integration scripts: {@code new DocuSignService()}.
     */
    public DocuSignService() {
        this.authService     = new DocuSignAuthService();
        this.envelopeService = new DocuSignEnvelopeService();
        this.statusService   = new DocuSignStatusService();
        this.documentService = new DocuSignDocumentService();
    }

    /**
     * Constructor for unit testing or custom delegate injection.
     */
    public DocuSignService(
            DocuSignAuthService authService,
            DocuSignEnvelopeService envelopeService,
            DocuSignStatusService statusService,
            DocuSignDocumentService documentService) {
        this.authService     = authService;
        this.envelopeService = envelopeService;
        this.statusService   = statusService;
        this.documentService = documentService;
    }

    // ════════════════════════════════════════════════════════════════════════
    // 1. Authentication — JWT Grant
    // ════════════════════════════════════════════════════════════════════════

    /**
     * Authenticates with DocuSign using the JWT User Token Grant.
     *
     * @param integrationKey   DocuSign Integration Key (OAuth Client ID).
     * @param userId           DocuSign user GUID to impersonate.
     * @param privateKeyPem    RSA private key in PKCS#8 PEM format.
     * @param oAuthBasePath    OAuth host: {@code account-d.docusign.com} (sandbox)
     *                         or {@code account.docusign.com} (production).
     * @param expiresInSeconds Token lifetime in seconds (maximum 3600).
     * @param scopes           Space-separated OAuth scopes,
     *                         e.g. {@code "signature impersonation"}.
     * @return {@link AuthResponse} with {@code accessToken}, {@code accountId},
     *         and {@code baseUri} needed for subsequent calls.
     * @throws com.ibm.baw.docusign.exception.DocuSignException on any failure.
     */
    public AuthResponse authenticate(
            String integrationKey,
            String userId,
            String privateKeyPem,
            String oAuthBasePath,
            long   expiresInSeconds,
            String scopes) {

        return authService.authenticate(
                integrationKey, userId, privateKeyPem,
                oAuthBasePath, expiresInSeconds, scopes);
    }

    /**
     * Authenticates using a fully populated {@link AuthRequest} object.
     * Convenient when BAW process variables are mapped to a single complex BO.
     *
     * @param request populated {@link AuthRequest}; must not be {@code null}.
     * @return {@link AuthResponse}
     */
    public AuthResponse authenticate(AuthRequest request) {
        return authService.authenticate(request);
    }

    // ════════════════════════════════════════════════════════════════════════
    // 2. Send Envelope
    // ════════════════════════════════════════════════════════════════════════

    /**
     * Creates and sends a DocuSign envelope.
     *
     * @param accessToken  Bearer token from {@link #authenticate}.
     * @param accountId    DocuSign account ID from the auth response.
     * @param baseUri      DocuSign REST API base URI from the auth response.
     * @param emailSubject Subject line of the notification email.
     * @param status       {@code "sent"} to send immediately; {@code "created"} to draft.
     * @param documents    One or more {@link DocumentInfo} — Base64-encoded content required.
     * @param recipients   One or more {@link RecipientInfo} — name, email, recipientId required.
     * @return {@link SendEnvelopeResponse} with the new {@code envelopeId} and {@code status}.
     * @throws com.ibm.baw.docusign.exception.DocuSignException on any failure.
     */
    public SendEnvelopeResponse sendEnvelope(
            String accessToken,
            String accountId,
            String baseUri,
            String emailSubject,
            String status,
            List<DocumentInfo>  documents,
            List<RecipientInfo> recipients) {

        return envelopeService.sendEnvelope(
                accessToken, accountId, baseUri,
                emailSubject, status, documents, recipients);
    }

    /**
     * Sends an envelope using a fully populated {@link SendEnvelopeRequest} object.
     *
     * @param request populated request object; must not be {@code null}.
     * @return {@link SendEnvelopeResponse}
     */
    public SendEnvelopeResponse sendEnvelope(SendEnvelopeRequest request) {
        return envelopeService.sendEnvelope(request);
    }

    /**
     * BAW-compatible flat-string overload — every parameter is a plain {@code String},
     * making this the recommended method to call from a BAW Java Integration service.
     *
     * <p>Sends an envelope with a single document to a single signer recipient.
     * All {@code List<>} complexity is handled internally.
     *
     * <h3>BAW Java Integration input mapping</h3>
     * <table border="1">
     *   <tr><th>Parameter</th><th>BAW Type</th><th>Example value</th></tr>
     *   <tr><td>accessToken</td><td>String</td><td>tw.local.accessToken</td></tr>
     *   <tr><td>accountId</td><td>String</td><td>tw.local.accountId</td></tr>
     *   <tr><td>baseUri</td><td>String</td><td>tw.local.baseUri</td></tr>
     *   <tr><td>emailSubject</td><td>String</td><td>"Please sign the contract"</td></tr>
     *   <tr><td>status</td><td>String</td><td>"sent"</td></tr>
     *   <tr><td>documentBase64</td><td>String</td><td>tw.local.documentBase64</td></tr>
     *   <tr><td>fileName</td><td>String</td><td>"Contract.pdf"</td></tr>
     *   <tr><td>signerName</td><td>String</td><td>tw.local.signerName</td></tr>
     *   <tr><td>signerEmail</td><td>String</td><td>tw.local.signerEmail</td></tr>
     * </table>
     *
     * @param accessToken    Bearer token from {@link #authenticate}.
     * @param accountId      DocuSign account ID from the auth response.
     * @param baseUri        DocuSign REST API base URI from the auth response.
     * @param emailSubject   Subject line of the notification email.
     * @param status         {@code "sent"} to dispatch immediately; {@code "created"} to draft.
     * @param documentBase64 Base64-encoded bytes of the document.
     * @param fileName       File name with extension, e.g. {@code "Contract.pdf"}.
     * @param signerName     Full name of the signer.
     * @param signerEmail    Email address of the signer.
     * @return {@link SendEnvelopeResponse} with the new {@code envelopeId} and {@code status}.
     * @throws com.ibm.baw.docusign.exception.DocuSignException on any failure.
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

        return envelopeService.sendEnvelope(
                accessToken, accountId, baseUri,
                emailSubject, status,
                documentBase64, fileName,
                signerName, signerEmail);
    }

    // ════════════════════════════════════════════════════════════════════════
    // 3. Check Envelope Status
    // ════════════════════════════════════════════════════════════════════════

    /**
     * Returns the current status of a DocuSign envelope.
     *
     * @param accessToken Bearer token from {@link #authenticate}.
     * @param accountId   DocuSign account ID from the auth response.
     * @param baseUri     DocuSign REST API base URI from the auth response.
     * @param envelopeId  Envelope ID returned by {@link #sendEnvelope}.
     * @return {@link EnvelopeStatusResponse} — {@code status} is one of:
     *         {@code created, sent, delivered, signed, completed, declined, voided}.
     * @throws com.ibm.baw.docusign.exception.DocuSignException on any failure.
     */
    public EnvelopeStatusResponse getEnvelopeStatus(
            String accessToken,
            String accountId,
            String baseUri,
            String envelopeId) {

        return statusService.getEnvelopeStatus(accessToken, accountId, baseUri, envelopeId);
    }

    /**
     * Returns envelope status using a fully populated {@link EnvelopeStatusRequest}.
     *
     * @param request populated request object; must not be {@code null}.
     * @return {@link EnvelopeStatusResponse}
     */
    public EnvelopeStatusResponse getEnvelopeStatus(EnvelopeStatusRequest request) {
        return statusService.getEnvelopeStatus(request);
    }

    // ════════════════════════════════════════════════════════════════════════
    // 4. Fetch Signed Document
    // ════════════════════════════════════════════════════════════════════════

    /**
     * Downloads a signed document from a completed DocuSign envelope.
     *
     * <p>The envelope must be in {@code completed} status before calling this method;
     * DocuSign returns HTTP 400 for envelopes that are not yet fully signed.
     *
     * @param accessToken  Bearer token from {@link #authenticate}.
     * @param accountId    DocuSign account ID from the auth response.
     * @param baseUri      DocuSign REST API base URI from the auth response.
     * @param envelopeId   Envelope ID returned by {@link #sendEnvelope}.
     * @param documentId   Document ID within the envelope (e.g. {@code "1"}),
     *                     or {@code "combined"} to download all documents merged into one PDF.
     * @param documentName Suggested filename for the downloaded bytes (caller use only;
     *                     does not affect the API call). Pass {@code null} to auto-generate.
     * @return {@link SignedDocumentResponse} containing raw PDF bytes and metadata.
     * @throws com.ibm.baw.docusign.exception.DocuSignException on any failure.
     */
    public SignedDocumentResponse getSignedDocument(
            String accessToken,
            String accountId,
            String baseUri,
            String envelopeId,
            String documentId,
            String documentName) {

        return documentService.getSignedDocument(
                accessToken, accountId, baseUri, envelopeId, documentId, documentName);
    }

    /**
     * Downloads all documents in the envelope merged into a single combined PDF.
     *
     * @param accessToken Bearer token from {@link #authenticate}.
     * @param accountId   Account ID from the auth response.
     * @param baseUri     REST API base URI from the auth response.
     * @param envelopeId  Envelope ID returned by {@link #sendEnvelope}.
     * @return {@link SignedDocumentResponse} with the combined PDF bytes.
     * @throws com.ibm.baw.docusign.exception.DocuSignException on any failure.
     */
    public SignedDocumentResponse getCombinedDocument(
            String accessToken,
            String accountId,
            String baseUri,
            String envelopeId) {

        return documentService.getCombinedDocument(accessToken, accountId, baseUri, envelopeId);
    }

    /**
     * BAW-compatible all-String overload — downloads the combined signed PDF and
     * returns it as a Base64-encoded {@code String}.
     *
     * <p>This is the <strong>recommended method to call from a BAW Java Integration
     * service</strong> for retrieving a signed document. The returned value can be
     * stored directly in a BAW {@code String} process variable without any
     * additional JavaScript conversion in the output-mapping script.
     *
     * <h3>BAW Java Integration input mapping</h3>
     * <table border="1">
     *   <tr><th>Parameter</th><th>BAW Type</th><th>Example value</th></tr>
     *   <tr><td>accessToken</td><td>String</td><td>tw.local.accessToken</td></tr>
     *   <tr><td>accountId</td><td>String</td><td>tw.local.accountId</td></tr>
     *   <tr><td>baseUri</td><td>String</td><td>tw.local.baseUri</td></tr>
     *   <tr><td>envelopeId</td><td>String</td><td>tw.local.envelopeId</td></tr>
     * </table>
     *
     * <h3>BAW Java Integration output mapping (simplified)</h3>
     * <pre>
     *   tw.local.signedDocument.documentBase64 = outputObject;
     * </pre>
     *
     * @param accessToken Bearer token from {@link #authenticate}.
     * @param accountId   Account ID from the auth response.
     * @param baseUri     REST API base URI from the auth response.
     * @param envelopeId  Envelope ID returned by {@link #sendEnvelope}.
     * @return Base64-encoded {@code String} of the combined signed PDF.
     * @throws com.ibm.baw.docusign.exception.DocuSignException on any failure.
     */
    public String getCombinedDocumentAsBase64(
            String accessToken,
            String accountId,
            String baseUri,
            String envelopeId) {

        return documentService.getCombinedDocumentAsBase64(accessToken, accountId, baseUri, envelopeId);
    }
}
