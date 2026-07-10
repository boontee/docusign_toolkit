package com.ibm.baw.docusign.service;

import com.ibm.baw.docusign.exception.DocuSignException;
import com.ibm.baw.docusign.internal.JsonUtil;
import com.ibm.baw.docusign.model.AuthRequest;
import com.ibm.baw.docusign.model.DocumentInfo;
import com.ibm.baw.docusign.model.EnvelopeStatusRequest;
import com.ibm.baw.docusign.model.RecipientInfo;
import com.ibm.baw.docusign.model.SendEnvelopeRequest;
import org.junit.Test;

import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.fail;

/**
 * Unit tests for parameter validation and internal utility classes.
 * No live DocuSign credentials required — all tests exercise guard-clause logic.
 */
public class DocuSignServiceValidationTest {

    private final DocuSignService service = new DocuSignService();

    // ── Authentication guard clauses ─────────────────────────────────────────

    @Test
    public void authenticate_nullRequest_throwsDocuSignException() {
        try {
            service.authenticate((AuthRequest) null);
            fail("Expected DocuSignException");
        } catch (DocuSignException e) {
            assertEquals("INVALID_REQUEST", e.getErrorCode());
        }
    }

    @Test
    public void authenticate_blankIntegrationKey_throwsDocuSignException() {
        try {
            service.authenticate("", "uid", "key", "host", 3600, "signature");
            fail("Expected DocuSignException");
        } catch (DocuSignException e) {
            assertEquals("INVALID_PARAM", e.getErrorCode());
        }
    }

    @Test
    public void authenticate_blankUserId_throwsDocuSignException() {
        try {
            service.authenticate("ikey", "  ", "key", "host", 3600, "signature");
            fail("Expected DocuSignException");
        } catch (DocuSignException e) {
            assertEquals("INVALID_PARAM", e.getErrorCode());
        }
    }

    @Test
    public void authenticate_blankPrivateKey_throwsDocuSignException() {
        try {
            service.authenticate("ikey", "uid", "", "host", 3600, "signature");
            fail("Expected DocuSignException");
        } catch (DocuSignException e) {
            assertEquals("INVALID_PARAM", e.getErrorCode());
        }
    }

    // ── Send envelope guard clauses ──────────────────────────────────────────

    @Test
    public void sendEnvelope_nullRequest_throwsDocuSignException() {
        try {
            service.sendEnvelope((SendEnvelopeRequest) null);
            fail("Expected DocuSignException");
        } catch (DocuSignException e) {
            assertEquals("INVALID_REQUEST", e.getErrorCode());
        }
    }

    @Test
    public void sendEnvelope_emptyDocuments_throwsDocuSignException() {
        try {
            RecipientInfo r = new RecipientInfo();
            r.setName("Test"); r.setEmail("test@example.com");
            service.sendEnvelope("tok", "acct", "https://base", "subj", "sent",
                    Collections.emptyList(), Collections.singletonList(r));
            fail("Expected DocuSignException");
        } catch (DocuSignException e) {
            assertEquals("INVALID_PARAM", e.getErrorCode());
        }
    }

    @Test
    public void sendEnvelope_emptyRecipients_throwsDocuSignException() {
        try {
            DocumentInfo d = new DocumentInfo();
            d.setDocumentName("doc"); d.setDocumentBase64("base64"); d.setFileExtension("pdf");
            service.sendEnvelope("tok", "acct", "https://base", "subj", "sent",
                    Collections.singletonList(d), Collections.emptyList());
            fail("Expected DocuSignException");
        } catch (DocuSignException e) {
            assertEquals("INVALID_PARAM", e.getErrorCode());
        }
    }

    // ── Get combined document (Base64) guard clauses ─────────────────────────

    @Test
    public void getCombinedDocumentAsBase64_blankAccessToken_throwsDocuSignException() {
        try {
            service.getCombinedDocumentAsBase64("", "acct", "https://base", "env-id");
            fail("Expected DocuSignException");
        } catch (DocuSignException e) {
            assertEquals("INVALID_PARAM", e.getErrorCode());
        }
    }

    @Test
    public void getCombinedDocumentAsBase64_blankEnvelopeId_throwsDocuSignException() {
        try {
            service.getCombinedDocumentAsBase64("tok", "acct", "https://base", "");
            fail("Expected DocuSignException");
        } catch (DocuSignException e) {
            assertEquals("INVALID_PARAM", e.getErrorCode());
        }
    }

    @Test
    public void getCombinedDocumentAsBase64_blankAccountId_throwsDocuSignException() {
        try {
            service.getCombinedDocumentAsBase64("tok", "", "https://base", "env-id");
            fail("Expected DocuSignException");
        } catch (DocuSignException e) {
            assertEquals("INVALID_PARAM", e.getErrorCode());
        }
    }

    // ── Envelope status guard clauses ────────────────────────────────────────

    @Test
    public void getEnvelopeStatus_nullRequest_throwsDocuSignException() {
        try {
            service.getEnvelopeStatus((EnvelopeStatusRequest) null);
            fail("Expected DocuSignException");
        } catch (DocuSignException e) {
            assertEquals("INVALID_REQUEST", e.getErrorCode());
        }
    }

    @Test
    public void getEnvelopeStatus_blankEnvelopeId_throwsDocuSignException() {
        try {
            service.getEnvelopeStatus("tok", "acct", "https://base", "");
            fail("Expected DocuSignException");
        } catch (DocuSignException e) {
            assertEquals("INVALID_PARAM", e.getErrorCode());
        }
    }

    // ── DocuSignException fields ──────────────────────────────────────────────

    @Test
    public void docuSignException_fieldsAreAccessible() {
        DocuSignException ex = new DocuSignException("TEST_CODE", 400, "test message", null);
        assertEquals("TEST_CODE", ex.getErrorCode());
        assertEquals(400, ex.getHttpStatus());
        assertEquals("test message", ex.getMessage());
        assertNotNull(ex.toString());
    }

    // ── JsonUtil unit tests ───────────────────────────────────────────────────

    @Test
    public void jsonUtil_getString_findsTopLevelField() {
        String json = "{\"access_token\":\"abc123\",\"expires_in\":3600}";
        assertEquals("abc123", JsonUtil.getString(json, "access_token"));
    }

    @Test
    public void jsonUtil_getString_returnsNullWhenMissing() {
        assertNull(JsonUtil.getString("{\"a\":\"b\"}", "missing"));
    }

    @Test
    public void jsonUtil_getLong_findsNumericField() {
        String json = "{\"expires_in\":3600,\"status\":\"sent\"}";
        assertEquals(3600L, JsonUtil.getLong(json, "expires_in"));
    }

    @Test
    public void jsonUtil_getLong_returnsMinusOneWhenMissing() {
        assertEquals(-1L, JsonUtil.getLong("{\"a\":\"b\"}", "missing"));
    }

    @Test
    public void jsonUtil_getFirstArrayObject_findsFirstObject() {
        String json = "{\"accounts\":[{\"account_id\":\"id1\",\"base_uri\":\"https://x\"}]}";
        String obj  = JsonUtil.getFirstArrayObject(json, "accounts");
        assertNotNull(obj);
        assertEquals("id1", JsonUtil.getString(obj, "account_id"));
        assertEquals("https://x", JsonUtil.getString(obj, "base_uri"));
    }

    @Test
    public void jsonUtil_getString_handlesEscapedQuotes() {
        String json = "{\"name\":\"O\\\"Brien\"}";
        assertEquals("O\\\"Brien", JsonUtil.getString(json, "name"));
    }
}
