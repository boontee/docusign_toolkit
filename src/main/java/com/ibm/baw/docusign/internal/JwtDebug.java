package com.ibm.baw.docusign.internal;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;

/**
 * Standalone diagnostic tool — run directly with:
 *
 * <pre>
 *   mvn package -q
 *   java -cp target/docusign-integration-service-1.0.0.jar \
 *        com.ibm.baw.docusign.internal.JwtDebug \
 *        private.key \
 *        YOUR-INTEGRATION-KEY \
 *        YOUR-USER-GUID \
 *        account-d.docusign.com
 * </pre>
 *
 * Prints the full JWT and validates that the key loads without errors.
 * Paste the JWT into https://jwt.io to inspect the payload.
 */
public class JwtDebug {

    public static void main(String[] args) throws Exception {
        if (args.length < 4) {
            System.err.println("Usage: JwtDebug <privateKeyFile> <integrationKey> <userId> <oAuthBasePath>");
            System.exit(1);
        }

        String keyFile        = args[0];
        String integrationKey = args[1];
        String userId         = args[2];
        String oAuthBasePath  = args[3];

        String pem = new String(Files.readAllBytes(Paths.get(keyFile)), StandardCharsets.UTF_8);

        System.out.println("=== Key file: " + keyFile);
        System.out.println("First line : " + pem.trim().split("\n")[0]);

        boolean isPkcs1 = pem.contains("BEGIN RSA PRIVATE KEY");
        System.out.println("Format     : " + (isPkcs1 ? "PKCS#1 (will convert to PKCS#8)" : "PKCS#8"));

        // Decode key
        String stripped = pem.replaceAll("-----[^-]+-----", "").replaceAll("\\s+", "");
        byte[] keyBytes = Base64.getDecoder().decode(stripped);
        System.out.println("DER length : " + keyBytes.length + " bytes");

        if (isPkcs1) {
            keyBytes = pkcs1ToPkcs8(keyBytes);
            System.out.println("PKCS#8 DER : " + keyBytes.length + " bytes after wrapping");
        }

        PrivateKey privateKey;
        try {
            PKCS8EncodedKeySpec spec = new PKCS8EncodedKeySpec(keyBytes);
            privateKey = KeyFactory.getInstance("RSA").generatePrivate(spec);
            System.out.println("Key loaded : OK  (" + privateKey.getAlgorithm() + ")");
        } catch (Exception e) {
            System.err.println("Key load FAILED: " + e.getMessage());
            e.printStackTrace();
            System.exit(2);
            return;
        }

        // Test-sign a small payload
        try {
            Signature sig = Signature.getInstance("SHA256withRSA");
            sig.initSign(privateKey);
            sig.update("test".getBytes(StandardCharsets.UTF_8));
            byte[] sigBytes = sig.sign();
            System.out.println("Sign test  : OK  (" + sigBytes.length + " bytes)");
        } catch (Exception e) {
            System.err.println("Sign FAILED: " + e.getMessage());
            System.exit(3);
            return;
        }

        // Build the actual JWT
        String jwt = JwtBuilder.build(integrationKey, userId, oAuthBasePath,
                "signature impersonation", 3600L, pem);

        String[] parts = jwt.split("\\.");
        System.out.println("\n=== JWT parts");
        System.out.println("Header  (b64) : " + parts[0]);
        System.out.println("Payload (b64) : " + parts[1]);
        System.out.println("Sig     (b64) : " + parts[2].substring(0, Math.min(20, parts[2].length())) + "...");
        System.out.println("\nHeader  (json): " + new String(Base64.getUrlDecoder().decode(padBase64(parts[0])), StandardCharsets.UTF_8));
        System.out.println("Payload (json): " + new String(Base64.getUrlDecoder().decode(padBase64(parts[1])), StandardCharsets.UTF_8));

        System.out.println("\n=== Full JWT (paste into https://jwt.io to inspect)");
        System.out.println(jwt);

        System.out.println("\n=== URL-encoded assertion (what gets sent to DocuSign)");
        System.out.println(java.net.URLEncoder.encode(jwt, "UTF-8"));
    }

    private static String padBase64(String s) {
        int pad = (4 - s.length() % 4) % 4;
        StringBuilder sb = new StringBuilder(s);
        for (int i = 0; i < pad; i++) sb.append('=');
        return sb.toString();
    }

    // ── Copy of JwtBuilder's key conversion (kept independent for debugging) ──

    private static byte[] pkcs1ToPkcs8(byte[] pkcs1Der) throws IOException {
        byte[] rsaOid = { 0x2a, (byte)0x86, 0x48, (byte)0x86, (byte)0xf7,
                          0x0d, 0x01, 0x01, 0x01 };
        java.io.ByteArrayOutputStream algId = new java.io.ByteArrayOutputStream();
        algId.write(0x06); algId.write(rsaOid.length); algId.write(rsaOid);
        algId.write(0x05); algId.write(0x00);
        byte[] algIdSeq   = derSequence(algId.toByteArray());
        byte[] octetString = derOctetString(pkcs1Der);
        byte[] version     = { 0x02, 0x01, 0x00 };
        java.io.ByteArrayOutputStream outer = new java.io.ByteArrayOutputStream();
        outer.write(version); outer.write(algIdSeq); outer.write(octetString);
        return derSequence(outer.toByteArray());
    }

    private static byte[] derSequence(byte[] c) throws IOException {
        java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
        o.write(0x30); writeDerLength(o, c.length); o.write(c); return o.toByteArray();
    }

    private static byte[] derOctetString(byte[] c) throws IOException {
        java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
        o.write(0x04); writeDerLength(o, c.length); o.write(c); return o.toByteArray();
    }

    private static void writeDerLength(java.io.ByteArrayOutputStream o, int len) {
        if (len < 0x80) { o.write(len); }
        else if (len <= 0xFF) { o.write(0x81); o.write(len); }
        else { o.write(0x82); o.write((len>>8)&0xFF); o.write(len&0xFF); }
    }
}
