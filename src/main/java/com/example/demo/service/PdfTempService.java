package com.example.demo.service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Comparator;
import java.util.stream.Stream;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import com.example.demo.DTO.DocumentInfoDTO;
import com.example.demo.DTO.VacationRequestDTO;
import com.example.demo.enums.WatermarkType;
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
import com.itextpdf.html2pdf.ConverterProperties;
import com.itextpdf.html2pdf.resolver.font.DefaultFontProvider;

@Service
public class PdfTempService {

    public byte[] generateVacationRequestPdf(VacationRequestDTO request) {
        try {
            String verificationCode = UUID.randomUUID().toString();
            String issuedDate = LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"));
            String verificationUrl = "http://localhost:8080/api/documents/vacation-request/verify/" + verificationCode
                    + "/pdf";
            String qrCodeBase64 = generateQrCodeBase64(verificationUrl);

            String html = loadHtmlTemplate("templates/vacation-request.html");
            html = fillVacationTemplate(
                    html,
                    request,
                    issuedDate,
                    verificationUrl,
                    qrCodeBase64,
                    request.getSignature());

            byte[] pdfBytes = generatePdfFromHtml(html);

            if (request.getWatermarkType() != null && request.getWatermarkType() != WatermarkType.NONE) {
                pdfBytes = addWatermark(
                        pdfBytes,
                        request.getWatermarkType(),
                        request.getWatermarkText(),
                        request.getWatermarkImage());
            }

            String fileName = "vacation-request-" + System.currentTimeMillis() + ".pdf";
            String savedFilePath = savePdfToPathAndReturnPath(pdfBytes, "generated-pdfs", fileName);

            saveMetadataFile(
                    verificationCode,
                    request.getEmployeeName(),
                    "VACATION_REQUEST",
                    issuedDate,
                    savedFilePath);

            return pdfBytes;

        } catch (Exception e) {
            throw new RuntimeException("Error while generating vacation request PDF", e);
        }
    }

    private String generateQrCodeBase64(String text) {
        try {
            com.google.zxing.qrcode.QRCodeWriter writer = new com.google.zxing.qrcode.QRCodeWriter();
            com.google.zxing.common.BitMatrix bitMatrix = writer.encode(text, com.google.zxing.BarcodeFormat.QR_CODE,
                    200, 200);

            ByteArrayOutputStream pngOutputStream = new ByteArrayOutputStream();
            com.google.zxing.client.j2se.MatrixToImageWriter.writeToStream(
                    bitMatrix, "PNG", pngOutputStream);

            byte[] pngData = pngOutputStream.toByteArray();
            String base64 = Base64.getEncoder().encodeToString(pngData);

            return "data:image/png;base64," + base64;

        } catch (Exception e) {
            throw new RuntimeException("Failed to generate QR code", e);
        }
    }

    private String loadHtmlTemplate(String path) {
        try {
            ClassPathResource resource = new ClassPathResource(path);
            try (InputStream is = resource.getInputStream()) {
                return new String(is.readAllBytes(), StandardCharsets.UTF_8);
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to load HTML template", e);
        }
    }

    private String fillVacationTemplate(
            String html,
            VacationRequestDTO dto,
            String issuedDate,
            String verificationUrl,
            String qrCodeBase64,
            String signatureSource) {

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");

        html = html.replace("{{employeeName}}", safe(dto.getEmployeeName()));
        html = html.replace("{{startDate}}", formatDate(dto.getStartDate(), formatter));
        html = html.replace("{{endDate}}", formatDate(dto.getEndDate(), formatter));
        html = html.replace("{{returnDate}}", formatDate(dto.getReturnDate(), formatter));
        html = html.replace("{{workingDays}}", String.valueOf(dto.getWorkingDays()));

        html = html.replace("{{issuedDate}}", safe(issuedDate));
        html = html.replace("{{verificationUrl}}", safe(verificationUrl));
        html = html.replace("{{qrCode}}", safe(qrCodeBase64));
        html = html.replace("{{signature}}", buildImageDataUrl(signatureSource));

        return html;
    }

    private byte[] generatePdfFromHtml(String html) {
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {

            ConverterProperties props = new ConverterProperties();

            DefaultFontProvider fontProvider = new DefaultFontProvider(false, false, false);

            ClassPathResource resource = new ClassPathResource("fonts/CenturyGothicPaneuropeanLight.ttf");

            fontProvider.addFont(resource.getFile().getAbsolutePath());

            props.setFontProvider(fontProvider);

            HtmlConverter.convertToPdf(html, outputStream, props);

            return outputStream.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Failed to generate PDF", e);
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

    private String buildImageDataUrl(String source) {
        try {
            if (source == null || source.isBlank()) {
                return "";
            }

            byte[] bytes = loadBytes(source);
            String base64 = Base64.getEncoder().encodeToString(bytes);

            return "data:image/png;base64," + base64;

        } catch (Exception e) {
            throw new RuntimeException("Failed to load image", e);
        }
    }

    private byte[] loadBytes(String source) {
        try {
            if (source == null || source.isBlank()) {
                throw new RuntimeException("Source is empty");
            }

            if (source.startsWith("classpath:")) {
                String path = source.replace("classpath:", "");
                try (InputStream is = getClass().getClassLoader().getResourceAsStream(path)) {
                    if (is == null) {
                        throw new RuntimeException("Resource not found: " + path);
                    }
                    return is.readAllBytes();
                }
            }

            if (source.startsWith("http://") || source.startsWith("https://")) {
                return loadFromUrl(source);
            }

            return Files.readAllBytes(Paths.get(source));

        } catch (Exception e) {
            throw new RuntimeException("Failed to load bytes from source: " + source, e);
        }
    }

    private byte[] loadFromUrl(String source) throws Exception {
        HttpClient client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(source))
                .header("User-Agent", "PdfTempService/1.0")
                .header("Accept", "image/png,image/jpeg,image/webp,image/*;q=0.8,*/*;q=0.5")
                .GET()
                .build();

        HttpResponse<byte[]> response = client.send(
                request,
                HttpResponse.BodyHandlers.ofByteArray());

        int status = response.statusCode();
        if (status < 200 || status >= 300) {
            throw new RuntimeException("Failed to load image from URL. Status: " + status);
        }

        String contentType = response.headers()
                .firstValue("Content-Type")
                .orElse("");

        if (!contentType.startsWith("image/")) {
            throw new RuntimeException("URL did not return an image. Content-Type: " + contentType);
        }

        return response.body();
    }

    private String savePdfToPathAndReturnPath(byte[] pdfBytes, String directoryPath, String fileName) {
        try {
            Path dirPath = Paths.get(directoryPath);

            if (!Files.exists(dirPath)) {
                Files.createDirectories(dirPath);
            }

            Path filePath = dirPath.resolve(fileName);
            Files.write(filePath, pdfBytes);

            System.out.println("PDF saved at: " + filePath.toAbsolutePath());
            return filePath.toAbsolutePath().toString();

        } catch (Exception e) {
            throw new RuntimeException("Failed to save PDF to path", e);
        }
    }

    private void saveMetadataFile(
            String verificationCode,
            String employeeName,
            String documentType,
            String issuedDate,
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
                    + "issuedDate=" + issuedDate + System.lineSeparator()
                    + "filePath=" + filePath + System.lineSeparator()
                    + "documentType=VACATION_REQUEST" + System.lineSeparator()
                    + "valid=true" + System.lineSeparator();

            Files.writeString(metadataPath, content);

        } catch (Exception e) {
            throw new RuntimeException("Failed to save metadata file", e);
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
            html = html.replace("{{issuedDate}}", safe(metadata.get("issuedDate")));
            html = html.replace("{{documentType}}", safe(metadata.get("documentType")));

            String pdfUrl = "http://localhost:8080/api/documents/vacation-request/verify/" + code + "/pdf";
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

    private String safe(String value) {
        return value == null ? "" : value;
    }

    public List<DocumentInfoDTO> searchDocuments(DocumentInfoDTO search) {
        try {
            Path dirPath = Paths.get("generated-pdfs", "metadata");

            if (!Files.exists(dirPath)) {
                return new ArrayList<>();
            }

            if (!Files.exists(dirPath)) {
                return new ArrayList<>();
            }

            List<DocumentInfoDTO> documents = new ArrayList<>();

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
                                String issuedDate = metadata.getOrDefault("issuedDate", "");
                                String filePath = metadata.getOrDefault("filePath", "");
                                String documentType = metadata.getOrDefault("documentType", "");

                                boolean isVacation = "VACATION_REQUEST".equalsIgnoreCase(documentType);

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

                                boolean matchesIssuedDate = search.getIssuedDate() == null
                                        || search.getIssuedDate().isBlank()
                                        || issuedDate.toLowerCase().contains(search.getIssuedDate().toLowerCase());

                                boolean matchesFilePath = search.getFilePath() == null || search.getFilePath().isBlank()
                                        || filePath.toLowerCase().contains(search.getFilePath().toLowerCase());

                                boolean matchesDocumentType = search.getDocumentType() == null
                                        || search.getDocumentType().isBlank()
                                        || documentType.toLowerCase().contains(search.getDocumentType().toLowerCase());

                                if (isVacation && matchesVerificationCode
                                        && matchesEmployeeName
                                        && matchesReason
                                        && matchesIssuedDate
                                        && matchesFilePath
                                        && matchesDocumentType) {

                                    documents.add(new DocumentInfoDTO(
                                            verificationCode,
                                            employeeName,
                                            reason,
                                            issuedDate,
                                            filePath,
                                            documentType));
                                }

                            } catch (Exception e) {
                                throw new RuntimeException("Failed to read metadata file: " + path, e);
                            }
                        });
            }

            return documents;

        } catch (Exception e) {
            throw new RuntimeException("Failed to search documents", e);
        }
    }

    private String formatDate(LocalDate date, DateTimeFormatter formatter) {
        return date == null ? "" : date.format(formatter);
    }
}