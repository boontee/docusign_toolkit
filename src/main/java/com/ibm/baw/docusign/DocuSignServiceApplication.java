package com.ibm.baw.docusign;

import com.ibm.baw.docusign.exception.DocuSignException;
import com.ibm.baw.docusign.model.AuthResponse;
import com.ibm.baw.docusign.model.DocumentInfo;
import com.ibm.baw.docusign.model.EnvelopeStatusResponse;
import com.ibm.baw.docusign.model.RecipientInfo;
import com.ibm.baw.docusign.model.SendEnvelopeResponse;
import com.ibm.baw.docusign.model.SignedDocumentResponse;
import com.ibm.baw.docusign.service.DocuSignService;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Base64;
import java.util.Collections;

/**
 * Runnable demonstration of the four DocuSign integration APIs:
 *
 * <ol>
 *   <li>Authenticate via JWT User Token Grant</li>
 *   <li>Send an envelope with a document to a signer</li>
 *   <li>Poll envelope status until signing is complete</li>
 *   <li>Fetch the signed document and save it to disk</li>
 * </ol>
 *
 * <h2>Usage</h2>
 * All parameters are supplied as command-line arguments so nothing is hardcoded.
 *
 * <pre>
 * java -jar docusign-integration-service-1.0.0.jar \
 *   &lt;integrationKey&gt;      \
 *   &lt;userId&gt;              \
 *   &lt;privateKeyPemFile&gt;   \
 *   &lt;oAuthBasePath&gt;       \
 *   &lt;signerName&gt;          \
 *   &lt;signerEmail&gt;         \
 *   &lt;documentFilePath&gt;    \
 *   &lt;emailSubject&gt;
 * </pre>
 *
 * <h3>Example (sandbox)</h3>
 * <pre>
 * java -jar docusign-integration-service-1.0.0.jar \
 *   "xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx"         \
 *   "yyyyyyyy-yyyy-yyyy-yyyy-yyyyyyyyyyyy"         \
 *   "/path/to/private.key"                         \
 *   "account-d.docusign.com"                       \
 *   "John Smith"                                   \
 *   "john.smith@example.com"                       \
 *   "/path/to/contract.pdf"                        \
 *   "Please sign the attached contract"
 * </pre>
 *
 * <h3>Polling</h3>
 * After sending the envelope the program polls the status every 10 seconds
 * until a terminal state ({@code completed}, {@code declined}, or {@code voided})
 * is reached, or until 20 attempts (≈ 3 minutes 20 seconds) have elapsed.
 */
public class DocuSignServiceApplication {

    // Terminal envelope states — no point polling further
    private static final java.util.Set<String> TERMINAL_STATES = new java.util.HashSet<>(
            java.util.Arrays.asList("completed", "declined", "voided"));

    public static void main(String[] args) throws Exception {

        // ── Argument validation ───────────────────────────────────────────────
        if (args.length < 8) {
            System.err.println("Usage: DocuSignServiceApplication"
                    + " <integrationKey>"
                    + " <userId>"
                    + " <privateKeyPemFile>"
                    + " <oAuthBasePath>"
                    + " <signerName>"
                    + " <signerEmail>"
                    + " <documentFilePath>"
                    + " <emailSubject>");
            System.err.println();
            System.err.println("Example (sandbox):");
            System.err.println("  DocuSignServiceApplication"
                    + " \"xxxxxxxx-...\" \"yyyyyyyy-...\" \"/path/private.key\""
                    + " \"account-d.docusign.com\" \"John Smith\""
                    + " \"john@example.com\" \"/path/contract.pdf\""
                    + " \"Please sign\"");
            System.exit(1);
        }

        String integrationKey    = args[0];
        String userId            = args[1];
        String privateKeyPemFile = args[2];
        String oAuthBasePath     = args[3];
        String signerName        = args[4];
        String signerEmail       = args[5];
        String documentFilePath  = args[6];
        String emailSubject      = args[7];

        DocuSignService service = new DocuSignService();

        // ════════════════════════════════════════════════════════════════════
        // Step 1 — Authenticate via JWT Grant
        // ════════════════════════════════════════════════════════════════════
        System.out.println("═══════════════════════════════════════════════");
        System.out.println("Step 1: Authenticating via JWT User Token Grant");
        System.out.println("  Integration Key : " + integrationKey);
        System.out.println("  User ID         : " + userId);
        System.out.println("  OAuth Base Path : " + oAuthBasePath);
        System.out.println("  Private Key File: " + privateKeyPemFile);
        System.out.println("───────────────────────────────────────────────");

        // Read the private key PEM from disk — keeps credentials out of the
        // source code and out of the argument list (filename only is logged).
        String privateKeyPem = new String(
                Files.readAllBytes(Paths.get(privateKeyPemFile)),
                StandardCharsets.UTF_8);

        AuthResponse auth;
        try {
            auth = service.authenticate(
                    integrationKey,
                    userId,
                    privateKeyPem,
                    oAuthBasePath,
                    3600L,
                    "signature impersonation");
        } catch (DocuSignException e) {
            // Detect consent_required and print the exact browser URL to open
            if (e.getMessage() != null && e.getMessage().contains("consent_required")) {
                String consentUrl = "https://" + oAuthBasePath + "/oauth/auth"
                        + "?response_type=code"
                        + "&scope=signature%20impersonation"
                        + "&client_id=" + integrationKey
                        + "&redirect_uri=https%3A%2F%2Fwww.docusign.com";
                System.err.println();
                System.err.println("  ✗ One-time consent required.");
                System.err.println();
                System.err.println("  ACTION: Open the URL below in your browser,");
                System.err.println("          log in as your DocuSign sandbox user,");
                System.err.println("          and click ACCEPT. Then re-run this program.");
                System.err.println();
                System.err.println("  " + consentUrl);
                System.err.println();
                // Also attempt to open the browser automatically on macOS
                try {
                    Runtime.getRuntime().exec(new String[]{"open", consentUrl});
                    System.err.println("  (Browser opened automatically — check your browser.)");
                } catch (Exception ignored) {}
            } else {
                printError("Authentication failed", e);
            }
            System.exit(2);
            return;
        }

        System.out.println("  ✓ Access Token  : " + maskToken(auth.getAccessToken()));
        System.out.println("  ✓ Token Type    : " + auth.getTokenType());
        System.out.println("  ✓ Expires In    : " + auth.getExpiresIn() + " seconds");
        System.out.println("  ✓ Account ID    : " + auth.getAccountId());
        System.out.println("  ✓ Base URI      : " + auth.getBaseUri());

        // ════════════════════════════════════════════════════════════════════
        // Step 2 — Send envelope
        // ════════════════════════════════════════════════════════════════════
        System.out.println();
        System.out.println("═══════════════════════════════════════════════");
        System.out.println("Step 2: Sending envelope");
        System.out.println("  Signer Name  : " + signerName);
        System.out.println("  Signer Email : " + signerEmail);
        System.out.println("  Document     : " + documentFilePath);
        System.out.println("  Subject      : " + emailSubject);
        System.out.println("───────────────────────────────────────────────");

        // Read and Base64-encode the document
        byte[] documentBytes = Files.readAllBytes(Paths.get(documentFilePath));
        String documentBase64 = Base64.getEncoder().encodeToString(documentBytes);

        // Derive file extension from the path
        String fileName  = Paths.get(documentFilePath).getFileName().toString();
        String extension = fileName.contains(".")
                ? fileName.substring(fileName.lastIndexOf('.') + 1)
                : "pdf";

        DocumentInfo document = new DocumentInfo();
        document.setDocumentId("1");
        document.setDocumentName(fileName);
        document.setFileExtension(extension);
        document.setDocumentBase64(documentBase64);

        RecipientInfo recipient = new RecipientInfo();
        recipient.setRecipientId("1");
        recipient.setName(signerName);
        recipient.setEmail(signerEmail);
        recipient.setRoutingOrder("1");

        SendEnvelopeResponse envelope;
        try {
            envelope = service.sendEnvelope(
                    auth.getAccessToken(),
                    auth.getAccountId(),
                    auth.getBaseUri(),
                    emailSubject,
                    "sent",
                    Collections.singletonList(document),
                    Collections.singletonList(recipient));
        } catch (DocuSignException e) {
            printError("Send envelope failed", e);
            System.exit(3);
            return;
        }

        System.out.println("  ✓ Envelope ID     : " + envelope.getEnvelopeId());
        System.out.println("  ✓ Status          : " + envelope.getStatus());
        System.out.println("  ✓ Status DateTime : " + envelope.getStatusDateTime());
        System.out.println("  ✓ URI             : " + envelope.getUri());

        // ════════════════════════════════════════════════════════════════════
        // Step 3 — Poll envelope status until terminal state or timeout
        // ════════════════════════════════════════════════════════════════════
        System.out.println();
        System.out.println("═══════════════════════════════════════════════");
        System.out.println("Step 3: Polling envelope status");
        System.out.println("  Envelope ID : " + envelope.getEnvelopeId());
        System.out.println("  Polling every 10 s, up to 20 attempts (~3 min 20 s)");
        System.out.println("───────────────────────────────────────────────");

        String envelopeId    = envelope.getEnvelopeId();
        int    maxAttempts   = 20;
        int    pollIntervalMs = 10_000;
        String lastStatus    = null;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {

            EnvelopeStatusResponse statusResp;
            try {
                statusResp = service.getEnvelopeStatus(
                        auth.getAccessToken(),
                        auth.getAccountId(),
                        auth.getBaseUri(),
                        envelopeId);
            } catch (DocuSignException e) {
                printError("Status check failed on attempt " + attempt, e);
                // Non-fatal — keep polling unless it's an auth error
                if ("INVALID_PARAM".equals(e.getErrorCode())) break;
                sleepQuietly(pollIntervalMs);
                continue;
            }

            lastStatus = statusResp.getStatus();
            System.out.printf("  [%2d/%2d] Status: %-12s  Changed: %s%n",
                    attempt, maxAttempts,
                    lastStatus,
                    nullToEmpty(statusResp.getStatusChangedDateTime()));

            if (TERMINAL_STATES.contains(lastStatus)) {
                System.out.println();
                System.out.println("  ✓ Envelope reached terminal state: " + lastStatus);
                if ("completed".equals(lastStatus)) {
                    System.out.println("  ✓ Completed at : " + statusResp.getCompletedDateTime());
                }
                if (statusResp.getSenderName() != null) {
                    System.out.println("  ✓ Sender Name  : " + statusResp.getSenderName());
                    System.out.println("  ✓ Sender Email : " + statusResp.getSenderEmail());
                }
                break;
            }

            if (attempt < maxAttempts) {
                sleepQuietly(pollIntervalMs);
            } else {
                System.out.println();
                System.out.println("  ⚠ Max polling attempts reached."
                        + " Last status: " + lastStatus);
                System.out.println("  Re-run Step 3 later using envelope ID: " + envelopeId);
            }
        }

        // ════════════════════════════════════════════════════════════════════
        // Step 4 — Fetch signed document (only when envelope is completed)
        // ════════════════════════════════════════════════════════════════════
        System.out.println();
        System.out.println("═══════════════════════════════════════════════");
        System.out.println("Step 4: Fetching signed document");

        if (!"completed".equals(lastStatus)) {
            System.out.println("  ⚠ Envelope status is '" + nullToEmpty(lastStatus)
                    + "' — document download skipped.");
            System.out.println("  The envelope must reach 'completed' status before");
            System.out.println("  the signed document can be retrieved.");
        } else {
            System.out.println("  Downloading combined PDF for envelopeId=" + envelopeId);
            System.out.println("───────────────────────────────────────────────");

            // Build the output file path next to the original document
            String originalDir   = Paths.get(documentFilePath).toAbsolutePath().getParent().toString();
            String signedFileName = "signed-" + envelopeId + ".pdf";
            String signedFilePath = originalDir + java.io.File.separator + signedFileName;

            SignedDocumentResponse signedDoc;
            try {
                // "combined" merges all envelope documents into one PDF
                signedDoc = service.getCombinedDocument(
                        auth.getAccessToken(),
                        auth.getAccountId(),
                        auth.getBaseUri(),
                        envelopeId);
            } catch (DocuSignException e) {
                printError("Fetch signed document failed", e);
                System.err.println("  Envelope ID      : " + envelopeId);
                System.err.println("  You can retry this step independently.");
                signedDoc = null;
            }

            if (signedDoc != null) {
                // Save to disk
                Files.write(Paths.get(signedFilePath), signedDoc.getDocumentBytes());

                System.out.println("  ✓ Document ID    : " + signedDoc.getDocumentId());
                System.out.println("  ✓ Document Name  : " + signedDoc.getDocumentName());
                System.out.println("  ✓ MIME Type      : " + signedDoc.getMimeType());
                System.out.println("  ✓ Size           : " + signedDoc.getDocumentSize() + " bytes");
                System.out.println("  ✓ Saved to       : " + signedFilePath);
            }
        }

        System.out.println();
        System.out.println("═══════════════════════════════════════════════");
        System.out.println("Done.");
        System.out.println("  Envelope ID : " + envelopeId);
        System.out.println("  Final Status: " + nullToEmpty(lastStatus));
        System.out.println("═══════════════════════════════════════════════");
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    /** Masks all but the first 8 characters of a token for safe console output. */
    private static String maskToken(String token) {
        if (token == null || token.length() <= 8) return "***";
        return token.substring(0, 8) + "***";
    }

    private static String nullToEmpty(String s) {
        return s != null ? s : "(not set)";
    }

    private static void printError(String context, DocuSignException e) {
        System.err.println();
        System.err.println("  ✗ " + context);
        System.err.println("    Error Code : " + e.getErrorCode());
        System.err.println("    HTTP Status: " + e.getHttpStatus());
        System.err.println("    Message    : " + e.getMessage());
        if (e.getCause() != null) {
            System.err.println("    Caused by  : " + e.getCause().getMessage());
        }
    }

    private static void sleepQuietly(int millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}
