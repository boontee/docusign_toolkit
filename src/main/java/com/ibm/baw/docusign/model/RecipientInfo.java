package com.ibm.baw.docusign.model;

/**
 * A signer recipient for a DocuSign envelope.
 * Plain Java — no framework annotations, no Lombok.
 */
public class RecipientInfo {

    private String name;
    private String email;
    private String routingOrder = "1";
    private String recipientId  = "1";

    public RecipientInfo() {}

    /** Recipient's full name as it appears on the signature line. */
    public String getName()                     { return name; }
    public void   setName(String v)             { this.name = v; }

    /** Recipient's email address for DocuSign notification. */
    public String getEmail()                    { return email; }
    public void   setEmail(String v)            { this.email = v; }

    /**
     * Routing order (1 = first to sign). Increase for sequential multi-signer workflows.
     * Defaults to {@code "1"}.
     */
    public String getRoutingOrder()             { return routingOrder; }
    public void   setRoutingOrder(String v)     { this.routingOrder = v; }

    /** Client-side unique identifier for this recipient within the envelope. */
    public String getRecipientId()              { return recipientId; }
    public void   setRecipientId(String v)      { this.recipientId = v; }
}
