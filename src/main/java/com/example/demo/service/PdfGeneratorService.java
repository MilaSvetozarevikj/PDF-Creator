package com.example.demo.service;

import com.itextpdf.html2pdf.HtmlConverter;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import java.util.Base64;
import java.util.Map;

@Service
public class PdfGeneratorService {

    public String loadTemplate(String path) {
        try (InputStream inputStream = new ClassPathResource(path).getInputStream()) {
            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new RuntimeException("Failed to load template: " + path, e);
        }
    }

    public String replacePlaceholders(String html, Map<String, String> values) {
        for (Map.Entry<String, String> entry : values.entrySet()) {
            html = html.replace("{{" + entry.getKey() + "}}", safe(entry.getValue()));
        }
        return html;
    }

    public byte[] generatePdfFromHtml(String html) {
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            HtmlConverter.convertToPdf(html, outputStream);
            return outputStream.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate PDF from HTML", e);
        }
    }

    public String buildImageDataUrl(String imagePath) {
        try {
            if (imagePath == null || imagePath.isBlank()) {
                return "";
            }

            byte[] bytes;

            if (imagePath.startsWith("classpath:")) {
                String cleanPath = imagePath.replace("classpath:", "");
                try (InputStream inputStream = new ClassPathResource(cleanPath).getInputStream()) {
                    bytes = inputStream.readAllBytes();
                }
            } else {
                bytes = Files.readAllBytes(java.nio.file.Path.of(imagePath));
            }

            String base64 = Base64.getEncoder().encodeToString(bytes);
            return "data:image/png;base64," + base64;
        } catch (Exception e) {
            throw new RuntimeException("Failed to load image: " + imagePath, e);
        }
    }

    public String safe(String value) {
        return value == null ? "" : value;
    }

}