package com.example.demo.service;

import com.example.demo.DTO.WarningLetterDTO;
import com.example.demo.DTO.WarningLetterInfoDTO;
import com.example.demo.enums.WatermarkType;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.itextpdf.html2pdf.ConverterProperties;
import com.itextpdf.html2pdf.HtmlConverter;
import com.itextpdf.io.image.ImageData;
import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfPage;
import com.itextpdf.kernel.pdf.PdfReader;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.kernel.pdf.canvas.PdfCanvas;
import com.itextpdf.kernel.pdf.extgstate.PdfExtGState;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Image;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.VerticalAlignment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

@Service
public class WarningLetterService {

    public byte[] generateWarningLetterPdf(WarningLetterDTO request) {
        try {
            String verificationCode = UUID.randomUUID().toString();
            String issuedDate = LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"));
            String verificationUrl = "http://localhost:8080/api/documents/warning-letter/verify/" + verificationCode
                    + "/pdf";
            String qrCodeBase64 = generateQrCodeBase64(verificationUrl);

            String html = loadHtmlTemplate("templates/warning-letter.html");
            html = fillWarningLetterTemplate(
                    html,
                    request,
                    issuedDate,
                    verificationUrl,
                    qrCodeBase64,
                    request.getSignatureImage());

            byte[] pdfBytes = generatePdfFromHtml(html);

            if (request.getWatermarkType() != null && request.getWatermarkType() != WatermarkType.NONE) {
                pdfBytes = addWatermark(
                        pdfBytes,
                        request.getWatermarkType(),
                        request.getWatermarkText(),
                        request.getWatermarkImage());
            }

            String fileName = "warning-letter-" + System.currentTimeMillis() + ".pdf";
            String savedFilePath = savePdfToPathAndReturnPath(pdfBytes, "generated-pdfs", fileName);

            saveMetadataFile(
                    verificationCode,
                    request.getEmployeeName(),
                    request.getReason(),
                    "WARNING_LETTER",
                    savedFilePath);

            return pdfBytes;

        } catch (Exception e) {
            throw new RuntimeException("Error while generating warning letter PDF", e);
        }
    }

    private String fillWarningLetterTemplate(
            String html,
            WarningLetterDTO request,
            String issuedDate,
            String verificationUrl,
            String qrCodeBase64,
            String signatureSource) {
        String signatureImage = buildImageDataUrl(signatureSource);

        return html
                .replace("{{employeeName}}", safe(request.getEmployeeName()))
                .replace("{{position}}", safe(request.getPosition()))
                .replace("{{issueDate}}", formatDate(request.getIssueDate()))
                .replace("{{reason}}", safe(request.getReason()))
                .replace("{{description}}", safe(request.getDescription()))
                .replace("{{issuedBy}}", safe(request.getIssuedBy()))
                .replace("{{issuedDate}}", safe(issuedDate))
                .replace("{{verificationUrl}}", safe(verificationUrl))
                .replace("{{qrCode}}", safe(qrCodeBase64))
                .replace("{{signatureImage}}", safe(signatureImage));
    }

    private String loadHtmlTemplate(String templatePath) {
        try (InputStream inputStream = new ClassPathResource(templatePath).getInputStream()) {
            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new RuntimeException("Failed to load HTML template: " + templatePath, e);
        }
    }

    private byte[] generatePdfFromHtml(String html) {
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            ConverterProperties properties = new ConverterProperties();
            HtmlConverter.convertToPdf(html, outputStream, properties);
            return outputStream.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate PDF from HTML", e);
        }
    }

    private byte[] addWatermark(
            byte[] pdfBytes,
            WatermarkType type,
            String text,
            String imageSource) {

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {

            PdfDocument pdfDoc = new PdfDocument(
                    new PdfReader(new ByteArrayInputStream(pdfBytes)),
                    new PdfWriter(outputStream));

            Document document = new Document(pdfDoc, PageSize.A4);

            for (int i = 1; i <= pdfDoc.getNumberOfPages(); i++) {
                PdfPage page = pdfDoc.getPage(i);

                PdfCanvas canvas = new PdfCanvas(
                        page.newContentStreamAfter(),
                        page.getResources(),
                        pdfDoc);

                PdfExtGState gs = new PdfExtGState();
                gs.setFillOpacity(0.15f);

                canvas.saveState();
                canvas.setExtGState(gs);

                if (type == WatermarkType.TEXT && text != null && !text.isBlank()) {
                    Paragraph p = new Paragraph(text)
                            .setFontSize(48)
                            .setFontColor(ColorConstants.LIGHT_GRAY);

                    document.showTextAligned(
                            p,
                            297,
                            421,
                            i,
                            TextAlignment.CENTER,
                            VerticalAlignment.MIDDLE,
                            45);
                }

                if (type == WatermarkType.IMAGE && imageSource != null && !imageSource.isBlank()) {
                    byte[] imageBytes = loadBytes(imageSource);
                    ImageData imageData = ImageDataFactory.create(imageBytes);
                    Image image = new Image(imageData);

                    image.setFixedPosition(i, 10, 220);
                    image.setOpacity(0.12f);
                    image.scaleToFit(600, 600);

                    document.add(image);
                }

                canvas.restoreState();
            }

            document.close();
            return outputStream.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Failed to add watermark", e);
        }
    }

    private String generateQrCodeBase64(String text) {
        try {
            QRCodeWriter qrCodeWriter = new QRCodeWriter();
            BitMatrix bitMatrix = qrCodeWriter.encode(text, BarcodeFormat.QR_CODE, 200, 200);

            ByteArrayOutputStream pngOutputStream = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(bitMatrix, "PNG", pngOutputStream);

            String base64 = Base64.getEncoder().encodeToString(pngOutputStream.toByteArray());
            return "data:image/png;base64," + base64;

        } catch (Exception e) {
            throw new RuntimeException("Failed to generate QR code", e);
        }
    }

    private String buildImageDataUrl(String source) {
        try {
            if (source == null || source.isBlank()) {
                return "";
            }

            byte[] bytes = loadBytes(source);

            if (bytes == null || bytes.length == 0) {
                return "";
            }

            String base64 = Base64.getEncoder().encodeToString(bytes);
            return "data:image/png;base64," + base64;

        } catch (Exception e) {
            throw new RuntimeException("Failed to load image from source: " + source, e);
        }
    }

    private byte[] loadBytes(String source) {
        try {
            if (source == null || source.isBlank()) {
                throw new RuntimeException("Image source is empty");
            }

            if (source.startsWith("classpath:")) {
                String cleanPath = source.substring("classpath:".length());

                System.out.println("CLEAN PATH = " + cleanPath);

                try (InputStream inputStream = new ClassPathResource(cleanPath).getInputStream()) {
                    return inputStream.readAllBytes();
                }
            }

            Path path = Path.of(source);

            if (Files.exists(path)) {
                return Files.readAllBytes(path);
            }

            throw new RuntimeException("Image not found: " + source);

        } catch (Exception e) {
            throw new RuntimeException("Failed to load bytes from: " + source, e);
        }
    }

    private String savePdfToPathAndReturnPath(byte[] pdfBytes, String folderName, String fileName) {
        try {
            Path folderPath = Path.of(folderName);
            Files.createDirectories(folderPath);

            Path filePath = folderPath.resolve(fileName);
            Files.write(filePath, pdfBytes);

            return filePath.toAbsolutePath().toString();

        } catch (Exception e) {
            throw new RuntimeException("Failed to save PDF", e);
        }
    }

    private void saveMetadataFile(
            String verificationCode,
            String employeeName,
            String reason,
            String documentType,
            String filePath) {
        try {
            Path dirPath = Paths.get("generated-pdfs", "metadata");

            if (!Files.exists(dirPath)) {
                Files.createDirectories(dirPath);
            }

            Path metadataPath = dirPath.resolve(verificationCode + ".txt");

            String content = ""
                    + "verificationCode=" + verificationCode + System.lineSeparator()
                    + "employeeName=" + safe(employeeName) + System.lineSeparator()
                    + "reason=" + safe(reason) + System.lineSeparator()
                    + "documentType=" + safe(documentType) + System.lineSeparator()
                    + "filePath=" + safe(filePath) + System.lineSeparator()
                    + "createdAt=" + LocalDateTime.now() + System.lineSeparator()
                    + "valid=true" + System.lineSeparator();

            Files.writeString(metadataPath, content);

        } catch (Exception e) {
            throw new RuntimeException("Failed to save warning letter metadata file", e);
        }
    }

    public String buildVerifyPageHtml(String code) {
        try {
            Path metadataPath = Paths.get("generated-pdfs", "metadata", code + ".txt");

            if (!Files.exists(metadataPath)) {
                String html = loadHtmlTemplate("templates/verify-invalid.html");
                html = html.replace("{{code}}", safe(code));
                html = html.replace("{{message}}", "Document not found.");
                return html;
            }

            List<String> lines = Files.readAllLines(metadataPath);
            Map<String, String> metadata = new HashMap<>();

            for (String line : lines) {
                String[] parts = line.split("=", 2);
                if (parts.length == 2) {
                    metadata.put(parts[0], parts[1]);
                }
            }

            String html = loadHtmlTemplate("templates/verify-valid.html");
            html = html.replace("{{code}}", safe(code));
            html = html.replace("{{employeeName}}", safe(metadata.get("employeeName")));
            html = html.replace("{{reason}}", safe(metadata.get("reason")));
            html = html.replace("{{documentType}}", safe(metadata.get("documentType")));

            String pdfUrl = "http://localhost:8080/api/documents/warning-letter/verify/" + code + "/pdf";
            html = html.replace("{{pdfUrl}}", safe(pdfUrl));

            return html;

        } catch (Exception e) {
            String html = loadHtmlTemplate("templates/verify-invalid.html");
            html = html.replace("{{code}}", safe(code));
            html = html.replace("{{message}}", "Error while verifying document.");
            return html;
        }
    }

    public byte[] getVerifiedPdfBytes(String code) {
        try {
            Path metadataPath = Paths.get("generated-pdfs", "metadata", code + ".txt");

            if (!Files.exists(metadataPath)) {
                throw new RuntimeException("Document not found");
            }

            List<String> lines = Files.readAllLines(metadataPath);

            String filePath = null;

            for (String line : lines) {
                String[] parts = line.split("=", 2);
                if (parts.length == 2 && parts[0].equals("filePath")) {
                    filePath = parts[1].trim();
                    break;
                }
            }

            if (filePath == null || filePath.isBlank()) {
                throw new RuntimeException("PDF path not found in metadata");
            }

            Path pdfPath = Paths.get(filePath);

            if (!Files.exists(pdfPath)) {
                throw new RuntimeException("PDF file not found");
            }

            return Files.readAllBytes(pdfPath);

        } catch (Exception e) {
            throw new RuntimeException("Error opening verified PDF", e);
        }
    }

    public List<WarningLetterInfoDTO> searchWarningLetterDocuments(WarningLetterInfoDTO search) {
        try {
            Path dirPath = Paths.get("generated-pdfs", "metadata");

            if (!Files.exists(dirPath)) {
                return new ArrayList<>();
            }

            List<WarningLetterInfoDTO> documents = new ArrayList<>();

            try (Stream<Path> paths = Files.list(dirPath)) {
                paths.filter(path -> path.toString().endsWith(".txt"))
                        .sorted(Comparator.reverseOrder())
                        .forEach(path -> {
                            try {
                                List<String> lines = Files.readAllLines(path);
                                Map<String, String> metadata = new HashMap<>();

                                for (String line : lines) {
                                    String[] parts = line.split("=", 2);
                                    if (parts.length == 2) {
                                        metadata.put(parts[0], parts[1]);
                                    }
                                }

                                String verificationCode = metadata.getOrDefault("verificationCode", "");
                                String employeeName = metadata.getOrDefault("employeeName", "");
                                String reason = metadata.getOrDefault("reason", "");
                                String documentType = metadata.getOrDefault("documentType", "");

                                boolean isWarningLetter = "WARNING_LETTER".equalsIgnoreCase(documentType);

                                boolean matchesVerificationCode = search.getVerificationCode() == null
                                        || search.getVerificationCode().isBlank()
                                        || verificationCode.toLowerCase()
                                                .contains(search.getVerificationCode().toLowerCase());

                                boolean matchesEmployeeName = search.getEmployeeName() == null
                                        || search.getEmployeeName().isBlank()
                                        || employeeName.toLowerCase().contains(search.getEmployeeName().toLowerCase());

                                boolean matchesReason = search.getReason() == null
                                        || search.getReason().isBlank()
                                        || reason.toLowerCase().contains(search.getReason().toLowerCase());

                                if (isWarningLetter && matchesVerificationCode && matchesEmployeeName
                                        && matchesReason) {
                                    WarningLetterInfoDTO dto = new WarningLetterInfoDTO();
                                    dto.setVerificationCode(verificationCode);
                                    dto.setEmployeeName(employeeName);
                                    dto.setReason(reason);
                                    dto.setDocumentType(documentType);

                                    documents.add(dto);
                                }

                            } catch (Exception e) {
                                throw new RuntimeException("Failed to read metadata file: " + path, e);
                            }
                        });
            }

            return documents;

        } catch (Exception e) {
            throw new RuntimeException("Failed to search warning letter documents", e);
        }
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String formatDate(LocalDate date) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");
        return date == null ? "" : date.format(formatter);
    }
}