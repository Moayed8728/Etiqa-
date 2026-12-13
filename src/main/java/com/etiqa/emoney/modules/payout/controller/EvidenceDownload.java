package com.etiqa.emoney.modules.payout.controller;

import com.etiqa.emoney.modules.payout.model.SupportingDocument;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

public final class EvidenceDownload {
    private EvidenceDownload() {
    }

    public static ResponseEntity<byte[]> attachment(SupportingDocument document) {
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(document.getMediaType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(document.getFilename()).build().toString())
                .cacheControl(CacheControl.noStore())
                .body(document.getContent());
    }
}
