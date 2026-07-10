package com.ibm.baw.docusign;

import com.ibm.baw.docusign.result.AuthResult;
import com.ibm.baw.docusign.result.EnvelopeStatusResult;
import com.ibm.baw.docusign.result.SendEnvelopeResult;
import com.ibm.baw.docusign.result.SignedDocumentResult;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Unit tests for {@link DocuSignServiceFacade} — validates that:
 * <ul>
 *   <li>Blank / null inputs return a result POJO where {@code isSuccess() == false}
 *       and {@code getErrorCode() == "INVALID_PARAM"}.</li>
 *   <li>Methods never throw — every bad input yields a properly populated error result.</li>
 *   <li>Success path populates all expected getter fields.</li>
 * </ul>
 * No live DocuSign credentials required.
 */
public class DocuSignServiceFacadeTest {

    // ── authenticate ─────────────────────────────────────────────────────────

    @Test
    public void authenticate_blankIntegrationKey_returnsErrorResult() {
        AuthResult r = DocuSignServiceFacade.authenticate(
                "", "uid", "key", "host", 3600L, "signature");
        assertNotNull(r);
        assertFalse(r.isSuccess());
        assertEquals("INVALID_PARAM", r.getErrorCode());
        assertFalse(r.getErrorMessage().isEmpty());
    }

    @Test
    public void authenticate_blankUserId_returnsErrorResult() {
        AuthResult r = DocuSignServiceFacade.authenticate(
                "ikey", "", "key", "host", 3600L, "signature");
        assertNotNull(r);
        assertFalse(r.isSuccess());
        assertEquals("INVALID_PARAM", r.getErrorCode());
    }

    @Test
    public void authenticate_blankPrivateKey_returnsErrorResult() {
        AuthResult r = DocuSignServiceFacade.authenticate(
                "ikey", "uid", "", "host", 3600L, "signature");
        assertNotNull(r);
        assertFalse(r.isSuccess());
        assertEquals("INVALID_PARAM", r.getErrorCode());
    }

    @Test
    public void authenticate_blankOAuthBasePath_returnsErrorResult() {
        AuthResult r = DocuSignServiceFacade.authenticate(
                "ikey", "uid", "key", "", 3600L, "signature");
        assertNotNull(r);
        assertFalse(r.isSuccess());
        assertEquals("INVALID_PARAM", r.getErrorCode());
    }

    @Test
    public void authenticate_nullInputs_neverThrows() {
        // Any bad input must return a non-null error result — never throw
        AuthResult r = DocuSignServiceFacade.authenticate(
                null, null, null, null, 0L, null);
        assertNotNull(r);
        assertFalse(r.isSuccess());
        assertNotNull(r.getErrorCode());
        assertNotNull(r.getErrorMessage());
    }

    @Test
    public void authenticate_errorResult_hasEmptyTokenFields() {
        AuthResult r = DocuSignServiceFacade.authenticate(
                "", "uid", "key", "host", 3600L, "signature");
        assertFalse(r.isSuccess());
        // Token fields must be blank strings (never null) on error
        assertNotNull(r.getAccessToken());
        assertNotNull(r.getAccountId());
        assertNotNull(r.getBaseUri());
        assertEquals("", r.getAccessToken());
        assertEquals("", r.getAccountId());
        assertEquals("", r.getBaseUri());
    }

    // ── sendEnvelope ─────────────────────────────────────────────────────────

    @Test
    public void sendEnvelope_blankAccessToken_returnsErrorResult() {
        SendEnvelopeResult r = DocuSignServiceFacade.sendEnvelope(
                "", "acct", "https://base", "subj", "sent",
                "base64data", "doc.pdf", "John", "john@example.com");
        assertNotNull(r);
        assertFalse(r.isSuccess());
        assertEquals("INVALID_PARAM", r.getErrorCode());
    }

    @Test
    public void sendEnvelope_blankDocumentBase64_returnsErrorResult() {
        SendEnvelopeResult r = DocuSignServiceFacade.sendEnvelope(
                "tok", "acct", "https://base", "subj", "sent",
                "", "doc.pdf", "John", "john@example.com");
        assertNotNull(r);
        assertFalse(r.isSuccess());
        assertEquals("INVALID_PARAM", r.getErrorCode());
    }

    @Test
    public void sendEnvelope_blankFileName_returnsErrorResult() {
        SendEnvelopeResult r = DocuSignServiceFacade.sendEnvelope(
                "tok", "acct", "https://base", "subj", "sent",
                "b64data", "", "John", "john@example.com");
        assertNotNull(r);
        assertFalse(r.isSuccess());
        assertEquals("INVALID_PARAM", r.getErrorCode());
    }

    @Test
    public void sendEnvelope_blankSignerEmail_returnsErrorResult() {
        SendEnvelopeResult r = DocuSignServiceFacade.sendEnvelope(
                "tok", "acct", "https://base", "subj", "sent",
                "b64data", "doc.pdf", "John", "");
        assertNotNull(r);
        assertFalse(r.isSuccess());
        assertEquals("INVALID_PARAM", r.getErrorCode());
    }

    @Test
    public void sendEnvelope_nullInputs_neverThrows() {
        SendEnvelopeResult r = DocuSignServiceFacade.sendEnvelope(
                null, null, null, null, null, null, null, null, null);
        assertNotNull(r);
        assertFalse(r.isSuccess());
        assertNotNull(r.getErrorCode());
        assertNotNull(r.getErrorMessage());
    }

    @Test
    public void sendEnvelope_errorResult_hasEmptyEnvelopeFields() {
        SendEnvelopeResult r = DocuSignServiceFacade.sendEnvelope(
                "", "acct", "https://base", "subj", "sent",
                "b64", "f.pdf", "name", "email");
        assertFalse(r.isSuccess());
        assertNotNull(r.getEnvelopeId());
        assertEquals("", r.getEnvelopeId());
        assertEquals("", r.getStatus());
        assertEquals("", r.getStatusDateTime());
        assertEquals("", r.getUri());
    }

    // ── getEnvelopeStatus ────────────────────────────────────────────────────

    @Test
    public void getEnvelopeStatus_blankEnvelopeId_returnsErrorResult() {
        EnvelopeStatusResult r = DocuSignServiceFacade.getEnvelopeStatus(
                "tok", "acct", "https://base", "");
        assertNotNull(r);
        assertFalse(r.isSuccess());
        assertEquals("INVALID_PARAM", r.getErrorCode());
    }

    @Test
    public void getEnvelopeStatus_blankAccessToken_returnsErrorResult() {
        EnvelopeStatusResult r = DocuSignServiceFacade.getEnvelopeStatus(
                "", "acct", "https://base", "env-123");
        assertNotNull(r);
        assertFalse(r.isSuccess());
        assertEquals("INVALID_PARAM", r.getErrorCode());
    }

    @Test
    public void getEnvelopeStatus_nullInputs_neverThrows() {
        EnvelopeStatusResult r = DocuSignServiceFacade.getEnvelopeStatus(
                null, null, null, null);
        assertNotNull(r);
        assertFalse(r.isSuccess());
        assertNotNull(r.getErrorCode());
        assertNotNull(r.getErrorMessage());
    }

    @Test
    public void getEnvelopeStatus_errorResult_hasEmptyStatusFields() {
        EnvelopeStatusResult r = DocuSignServiceFacade.getEnvelopeStatus(
                "", "acct", "https://base", "env-123");
        assertFalse(r.isSuccess());
        // All status fields must be blank strings (never null) on error
        assertNotNull(r.getStatus());
        assertNotNull(r.getEnvelopeId());
        assertNotNull(r.getCompletedDateTime());
        assertEquals("", r.getStatus());
        assertEquals("", r.getEnvelopeId());
        assertEquals("", r.getCompletedDateTime());
        assertEquals("", r.getSenderEmail());
    }

    // ── getSignedDocument ────────────────────────────────────────────────────

    @Test
    public void getSignedDocument_blankEnvelopeId_returnsErrorResult() {
        SignedDocumentResult r = DocuSignServiceFacade.getSignedDocument(
                "tok", "acct", "https://base", "");
        assertNotNull(r);
        assertFalse(r.isSuccess());
        assertEquals("INVALID_PARAM", r.getErrorCode());
    }

    @Test
    public void getSignedDocument_blankBaseUri_returnsErrorResult() {
        SignedDocumentResult r = DocuSignServiceFacade.getSignedDocument(
                "tok", "acct", "", "env-123");
        assertNotNull(r);
        assertFalse(r.isSuccess());
        assertEquals("INVALID_PARAM", r.getErrorCode());
    }

    @Test
    public void getSignedDocument_nullInputs_neverThrows() {
        SignedDocumentResult r = DocuSignServiceFacade.getSignedDocument(
                null, null, null, null);
        assertNotNull(r);
        assertFalse(r.isSuccess());
        assertNotNull(r.getErrorCode());
        assertNotNull(r.getErrorMessage());
    }

    @Test
    public void getSignedDocument_errorResult_hasEmptyDocumentFields() {
        SignedDocumentResult r = DocuSignServiceFacade.getSignedDocument(
                "", "acct", "https://base", "env-123");
        assertFalse(r.isSuccess());
        assertNotNull(r.getDocumentBase64());
        assertNotNull(r.getDocumentName());
        assertNotNull(r.getMimeType());
        assertEquals("", r.getDocumentBase64());
        assertEquals("", r.getDocumentName());
        assertEquals("", r.getMimeType());
    }

    // ── Result object contract ────────────────────────────────────────────────

    @Test
    public void errorResult_toStringDoesNotThrow() {
        // toString() must be safe on error results
        AuthResult        ra = DocuSignServiceFacade.authenticate("", "u", "k", "h", 60, "s");
        SendEnvelopeResult rs = DocuSignServiceFacade.sendEnvelope("", "a", "b", "s", "sent", "d", "f.pdf", "n", "e");
        EnvelopeStatusResult rg = DocuSignServiceFacade.getEnvelopeStatus("t", "a", "b", "");
        SignedDocumentResult rd = DocuSignServiceFacade.getSignedDocument("t", "a", "b", "");

        assertNotNull(ra.toString());
        assertNotNull(rs.toString());
        assertNotNull(rg.toString());
        assertNotNull(rd.toString());
    }

    @Test
    public void authResult_ok_factory_populatesAllFields() {
        AuthResult r = AuthResult.ok("tok123", "Bearer", 3600L, "acct456", "https://na4.docusign.net");
        assertTrue(r.isSuccess());
        assertEquals("tok123",                    r.getAccessToken());
        assertEquals("Bearer",                    r.getTokenType());
        assertEquals(3600L,                        r.getExpiresIn());
        assertEquals("acct456",                   r.getAccountId());
        assertEquals("https://na4.docusign.net",  r.getBaseUri());
        assertEquals("",                           r.getErrorCode());
        assertEquals("",                           r.getErrorMessage());
    }

    @Test
    public void sendEnvelopeResult_ok_factory_populatesAllFields() {
        SendEnvelopeResult r = SendEnvelopeResult.ok("env-abc", "sent", "2024-01-01T00:00:00Z", "/v2/envelopes/env-abc");
        assertTrue(r.isSuccess());
        assertEquals("env-abc",                    r.getEnvelopeId());
        assertEquals("sent",                        r.getStatus());
        assertEquals("2024-01-01T00:00:00Z",        r.getStatusDateTime());
        assertEquals("/v2/envelopes/env-abc",       r.getUri());
        assertEquals("",                            r.getErrorCode());
        assertEquals("",                            r.getErrorMessage());
    }

    @Test
    public void envelopeStatusResult_ok_factory_populatesAllFields() {
        EnvelopeStatusResult r = EnvelopeStatusResult.ok(
                "env-abc", "completed", "2024-01-02T10:00:00Z",
                "Please sign", "2024-01-01T08:00:00Z", "2024-01-02T10:00:00Z",
                "2024-01-31T00:00:00Z", "Alice Sender", "alice@example.com");
        assertTrue(r.isSuccess());
        assertEquals("env-abc",               r.getEnvelopeId());
        assertEquals("completed",             r.getStatus());
        assertEquals("Please sign",           r.getEmailSubject());
        assertEquals("alice@example.com",     r.getSenderEmail());
        assertEquals("Alice Sender",          r.getSenderName());
        assertEquals("2024-01-02T10:00:00Z",  r.getCompletedDateTime());
        assertEquals("",                      r.getErrorCode());
    }

    @Test
    public void signedDocumentResult_ok_factory_populatesAllFields() {
        SignedDocumentResult r = SignedDocumentResult.ok("env-abc", "JVBERi0...");
        assertTrue(r.isSuccess());
        assertEquals("env-abc",                             r.getEnvelopeId());
        assertEquals("combined",                            r.getDocumentId());
        assertEquals("envelope-env-abc-combined.pdf",       r.getDocumentName());
        assertEquals("application/pdf",                     r.getMimeType());
        assertEquals("JVBERi0...",                          r.getDocumentBase64());
        assertEquals("",                                    r.getErrorCode());
    }
}
