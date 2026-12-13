package com.etiqa.emoney.modules.payout.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "supporting_documents")
public class SupportingDocument {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payout_id")
    private PayoutRequest payout;

    private String filename;
    private String mediaType;

    @Lob
    private byte[] content;

    private Instant createdAt;

    protected SupportingDocument() {
    }

    public SupportingDocument(PayoutRequest payout, String filename, String mediaType, byte[] content) {
        this.payout = payout;
        this.filename = filename;
        this.mediaType = mediaType;
        this.content = content.clone();
        this.createdAt = Instant.now();
    }

    public String getFilename() { return filename; }
    public String getMediaType() { return mediaType; }
    public byte[] getContent() { return content.clone(); }
}
