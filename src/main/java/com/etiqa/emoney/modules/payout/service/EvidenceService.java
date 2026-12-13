package com.etiqa.emoney.modules.payout.service;

import com.etiqa.emoney.exception.WorkflowException;
import com.etiqa.emoney.modules.payout.model.PayoutRequest;
import com.etiqa.emoney.modules.payout.model.SupportingDocument;
import java.io.IOException;
import java.util.Arrays;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class EvidenceService {
    private static final long MAX_BYTES = 2 * 1024 * 1024;
    private static final byte[] PDF = {'%', 'P', 'D', 'F', '-'};
    private static final byte[] JPEG = {(byte) 0xff, (byte) 0xd8, (byte) 0xff};
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1a, '\n'};

    public SupportingDocument read(PayoutRequest payout, MultipartFile file) {
        if (file.getSize() > MAX_BYTES) {
            throw new WorkflowException("Evidence must be 2 MB or smaller.");
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException failure) {
            throw new WorkflowException("The evidence file could not be read. Choose it again.");
        }

        String filename = file.getOriginalFilename() == null ? "" : file.getOriginalFilename()
                .replace('\\', '/').replaceAll("^.*/", "");
        String lowerName = filename.toLowerCase(Locale.ROOT);
        String mediaType;
        if (lowerName.endsWith(".pdf") && startsWith(bytes, PDF)) {
            mediaType = "application/pdf";
        } else if ((lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg")) && startsWith(bytes, JPEG)) {
            mediaType = "image/jpeg";
        } else if (lowerName.endsWith(".png") && startsWith(bytes, PNG)) {
            mediaType = "image/png";
        } else {
            throw new WorkflowException("Attach a PDF, JPG or PNG whose contents match its extension.");
        }

        String safeName = filename.replaceAll("[^a-zA-Z0-9._-]", "_");
        if (safeName.length() > 120) {
            safeName = "payout-evidence" + safeName.substring(safeName.lastIndexOf('.'));
        }
        return new SupportingDocument(payout, safeName, mediaType, bytes);
    }

    private boolean startsWith(byte[] content, byte[] signature) {
        return content.length > signature.length
                && Arrays.equals(content, 0, signature.length, signature, 0, signature.length);
    }
}
