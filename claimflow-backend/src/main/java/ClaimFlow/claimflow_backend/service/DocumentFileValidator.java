
package ClaimFlow.claimflow_backend.service;

import java.io.IOException;
import java.util.Locale;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
public class DocumentFileValidator {

    public void validate(MultipartFile file) throws IOException {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please select a file.");
        }

        String filename = file.getOriginalFilename();

        if (filename == null || !filename.contains(".")) {
            throw new IllegalArgumentException("Invalid file extension.");
        }

        String extension = filename.substring(
                filename.lastIndexOf('.') + 1
        ).toLowerCase(Locale.ROOT);

        byte[] content = file.getBytes();

        boolean validPdf =
                extension.equals("pdf")
                && startsWith(content, new byte[]{
                    0x25, 0x50, 0x44, 0x46
                });

        boolean validJpeg =
                (extension.equals("jpg") || extension.equals("jpeg"))
                && startsWith(content, new byte[]{
                    (byte) 0xFF, (byte) 0xD8, (byte) 0xFF
                });

        boolean validPng =
                extension.equals("png")
                && startsWith(content, new byte[]{
                    (byte) 0x89, 0x50, 0x4E, 0x47,
                    0x0D, 0x0A, 0x1A, 0x0A
                });

        if (!(validPdf || validJpeg || validPng)) {
            throw new IllegalArgumentException(
                    "Unsupported or invalid file type. "
                    + "Upload a valid PDF, JPG, JPEG or PNG file."
            );
        }
    }

    private boolean startsWith(byte[] file, byte[] signature) {

        if (file.length < signature.length) {
            return false;
        }

        for (int i = 0; i < signature.length; i++) {
            if (file[i] != signature[i]) {
                return false;
            }
        }

        return true;
    }
}
