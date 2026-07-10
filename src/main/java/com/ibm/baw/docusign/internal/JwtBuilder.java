package com.ibm.baw.docusign.internal;

import com.ibm.baw.docusign.exception.DocuSignException;

import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;

// Pure-JDK ASN.1 helpers for PKCS#1 → PKCS#8 wrapping (no BouncyCastle needed)
import java.io.ByteArrayOutputStream;
import java.io.IOException;

/**
 * Builds a DocuSign JWT Bearer Grant assertion signed with RSA-SHA256.
 *
 * <p>Uses only {@code java.security} — no third-party JWT library required.
 *
 * <p>JWT structure:
 * <pre>
 *   header  = {"typ":"JWT","alg":"RS256"}
 *   payload = {"iss":integrationKey,"sub":userId,"aud":oAuthBasePath,
 *               "iat":now,"exp":now+expiresInSeconds,
 *               "scope":"signature impersonation"}
 *   token   = base64url(header) + "." + base64url(payload) + "." + base64url(signature)
 * </pre>
 */
public final class JwtBuilder {

    private JwtBuilder() {}

    /**
     * Builds a signed JWT assertion.
     *
     * @param integrationKey   DocuSign Integration Key (OAuth Client ID).
     * @param userId           DocuSign user GUID to impersonate.
     * @param oAuthBasePath    OAuth host, e.g. {@code account-d.docusign.com}.
     * @param scope            Space-separated OAuth scopes.
     * @param expiresInSeconds Token lifetime (max 3600).
     * @param privateKeyPem    RSA private key in PKCS#8 PEM format.
     * @return Signed JWT string.
     * @throws DocuSignException if the key cannot be parsed or signing fails.
     */
    public static String build(
            String integrationKey,
            String userId,
            String oAuthBasePath,
            String scope,
            long expiresInSeconds,
            String privateKeyPem) {

        long now = System.currentTimeMillis() / 1000L;

        // ── Header ────────────────────────────────────────────────────────────
        String header = "{\"typ\":\"JWT\",\"alg\":\"RS256\"}";

        // ── Payload ───────────────────────────────────────────────────────────
        String payload = "{"
                + "\"iss\":\"" + integrationKey + "\","
                + "\"sub\":\"" + userId + "\","
                + "\"aud\":\"" + oAuthBasePath + "\","
                + "\"iat\":" + now + ","
                + "\"exp\":" + (now + expiresInSeconds) + ","
                + "\"scope\":\"" + scope + "\""
                + "}";

        String headerEncoded  = base64url(header.getBytes(StandardCharsets.UTF_8));
        String payloadEncoded = base64url(payload.getBytes(StandardCharsets.UTF_8));
        String signingInput   = headerEncoded + "." + payloadEncoded;

        // ── Signature ─────────────────────────────────────────────────────────
        try {
            PrivateKey privateKey = loadPrivateKey(privateKeyPem);
            Signature signer = Signature.getInstance("SHA256withRSA");
            signer.initSign(privateKey);
            signer.update(signingInput.getBytes(StandardCharsets.UTF_8));
            byte[] signatureBytes = signer.sign();
            return signingInput + "." + base64url(signatureBytes);
        } catch (DocuSignException e) {
            throw e;
        } catch (Exception e) {
            throw new DocuSignException("JWT_SIGN_ERROR",
                    "Failed to sign JWT: " + e.getMessage(), e);
        }
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    /**
     * Parses an RSA private key from PEM, handling both formats:
     * <ul>
     *   <li><b>PKCS#8</b> — {@code -----BEGIN PRIVATE KEY-----}
     *       (Java's {@code PKCS8EncodedKeySpec} accepts this directly)</li>
     *   <li><b>PKCS#1</b> — {@code -----BEGIN RSA PRIVATE KEY-----}
     *       (DocuSign Admin downloads this format; must be wrapped into a
     *       PKCS#8 DER envelope before Java can parse it)</li>
     * </ul>
     */
    private static PrivateKey loadPrivateKey(String pem) {
        boolean isPkcs1 = pem.contains("BEGIN RSA PRIVATE KEY");

        // Strip PEM headers/footers and all whitespace to get raw Base64
        String stripped = pem
                .replaceAll("-----[^-]+-----", "")
                .replaceAll("\\s+", "");

        byte[] keyBytes = Base64.getDecoder().decode(stripped);

        try {
            if (isPkcs1) {
                // Wrap PKCS#1 DER bytes inside a PKCS#8 AlgorithmIdentifier + BIT STRING
                // envelope so Java's KeyFactory can consume it.
                keyBytes = pkcs1ToPkcs8(keyBytes);
            }
            PKCS8EncodedKeySpec spec = new PKCS8EncodedKeySpec(keyBytes);
            return KeyFactory.getInstance("RSA").generatePrivate(spec);
        } catch (DocuSignException e) {
            throw e;
        } catch (Exception e) {
            throw new DocuSignException("KEY_PARSE_ERROR",
                    "Failed to parse RSA private key: " + e.getMessage(), e);
        }
    }

    /**
     * Wraps a PKCS#1 RSA private key DER byte array into a PKCS#8
     * {@code PrivateKeyInfo} structure that Java's {@code KeyFactory} accepts.
     *
     * <p>PKCS#8 PrivateKeyInfo ASN.1 structure:
     * <pre>
     * SEQUENCE {
     *   INTEGER 0                          -- version
     *   SEQUENCE {
     *     OID 1.2.840.113549.1.1.1         -- rsaEncryption
     *     NULL
     *   }
     *   OCTET STRING (pkcs1DerBytes)       -- the original PKCS#1 key wrapped
     * }
     * </pre>
     */
    private static byte[] pkcs1ToPkcs8(byte[] pkcs1Der) throws IOException {
        // RSA OID: 1.2.840.113549.1.1.1
        byte[] rsaOid = { 0x2a, (byte) 0x86, 0x48, (byte) 0x86, (byte) 0xf7,
                          0x0d, 0x01, 0x01, 0x01 };

        // AlgorithmIdentifier SEQUENCE { OID rsaEncryption, NULL }
        ByteArrayOutputStream algId = new ByteArrayOutputStream();
        algId.write(0x06);                        // OID tag
        algId.write(rsaOid.length);
        algId.write(rsaOid);
        algId.write(0x05); algId.write(0x00);     // NULL

        byte[] algIdBytes = algId.toByteArray();
        byte[] algIdSeq   = derSequence(algIdBytes);

        // OCTET STRING wrapping the PKCS#1 key
        byte[] octetString = derOctetString(pkcs1Der);

        // version INTEGER 0
        byte[] version = { 0x02, 0x01, 0x00 };

        // Outer SEQUENCE
        ByteArrayOutputStream outer = new ByteArrayOutputStream();
        outer.write(version);
        outer.write(algIdSeq);
        outer.write(octetString);

        return derSequence(outer.toByteArray());
    }

    /** Encodes {@code content} as an ASN.1 DER SEQUENCE. */
    private static byte[] derSequence(byte[] content) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(0x30);            // SEQUENCE tag
        writeDerLength(out, content.length);
        out.write(content);
        return out.toByteArray();
    }

    /** Encodes {@code content} as an ASN.1 DER OCTET STRING. */
    private static byte[] derOctetString(byte[] content) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(0x04);            // OCTET STRING tag
        writeDerLength(out, content.length);
        out.write(content);
        return out.toByteArray();
    }

    /**
     * Writes a DER length field (short or long form) to {@code out}.
     * Handles lengths up to 4 GB, which covers any realistic private key.
     */
    private static void writeDerLength(ByteArrayOutputStream out, int length) {
        if (length < 0x80) {
            out.write(length);
        } else if (length <= 0xFF) {
            out.write(0x81); out.write(length);
        } else if (length <= 0xFFFF) {
            out.write(0x82);
            out.write((length >> 8) & 0xFF);
            out.write(length & 0xFF);
        } else {
            out.write(0x83);
            out.write((length >> 16) & 0xFF);
            out.write((length >> 8)  & 0xFF);
            out.write(length & 0xFF);
        }
    }

    /** URL-safe Base64 encoding without padding, as required by JWT. */
    private static String base64url(byte[] data) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(data);
    }
}
