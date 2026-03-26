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
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Base64;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import com.example.demo.DTO.VacationRequestDTO;
import com.example.demo.enums.WatermarkType;
import com.itextpdf.html2pdf.HtmlConverter;
import com.itextpdf.io.image.ImageData;
import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.extgstate.PdfExtGState;
import com.itextpdf.kernel.pdf.PdfPage;
import com.itextpdf.kernel.pdf.PdfReader;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.kernel.pdf.canvas.PdfCanvas;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Image;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.VerticalAlignment;

@Service
public class PdfTempService {

    public byte[] generateVacationRequestPdf(
            VacationRequestDTO dto,
            WatermarkType watermarkType,
            String watermarkText,
            String watermarkImageSource,
            String signatureSource) {

        try {
            String html = loadHtmlTemplate("templates/vacation-request.html");
            html = fillVacationTemplate(html, dto, signatureSource);

            byte[] pdfBytes = generatePdfFromHtml(html);

            if (watermarkType != null && watermarkType != WatermarkType.NONE) {
                pdfBytes = addWatermark(
                        pdfBytes,
                        watermarkType,
                        watermarkText,
                        watermarkImageSource);
            }

            return pdfBytes;

        } catch (Exception e) {
            throw new RuntimeException("Error while generating vacation request PDF", e);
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

    private String fillVacationTemplate(String html, VacationRequestDTO dto, String signatureSource) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");

        html = html.replace("{{fullName}}", safe(dto.getFullName()));
        html = html.replace("{{startDate}}", formatDate(dto.getStartDate(), formatter));
        html = html.replace("{{endDate}}", formatDate(dto.getEndDate(), formatter));
        html = html.replace("{{returnDate}}", formatDate(dto.getReturnDate(), formatter));
        html = html.replace("{{workingDays}}", String.valueOf(dto.getWorkingDays()));

        html = html.replace("{{signatureImage}}", buildImageDataUrl(signatureSource));

        return html;
    }

    private byte[] generatePdfFromHtml(String html) {
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            HtmlConverter.convertToPdf(html, outputStream);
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

                    image.setFixedPosition(i, 140, 220);
                    image.setOpacity(0.12f);
                    image.scaleToFit(320, 320);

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

            return "data:static/png;base64," + base64;

        } catch (Exception e) {
            throw new RuntimeException("Failed to load image", e);
        }
    }

    private byte[] loadBytes(String source) {
        try {
            if (source.startsWith("classpath:")) {
                String path = source.replace("classpath:", "");
                try (InputStream is = getClass().getClassLoader().getResourceAsStream(path)) {
                    if (is == null)
                        throw new RuntimeException("Resource not found");
                    return is.readAllBytes();
                }
            }

            if (source.startsWith("http://") || source.startsWith("https://")) {
                return loadFromUrl(source);
            }

            return Files.readAllBytes(Paths.get(source));

        } catch (Exception e) {
            throw new RuntimeException("Failed to load bytes", e);
        }
    }

    private byte[] loadFromUrl(String source) throws Exception {
        HttpClient client = HttpClient.newHttpClient();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(source))
                .GET()
                .build();

        HttpResponse<byte[]> response = client.send(
                request,
                HttpResponse.BodyHandlers.ofByteArray());

        return response.body();
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String formatDate(LocalDate date, DateTimeFormatter formatter) {
        return date == null ? "" : date.format(formatter);
    }
}