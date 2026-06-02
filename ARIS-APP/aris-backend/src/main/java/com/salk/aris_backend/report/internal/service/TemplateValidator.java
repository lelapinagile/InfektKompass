package com.salk.aris_backend.report.internal.service;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Validates uploaded Thymeleaf report templates before they are persisted.
 *
 * <p>Rules enforced:
 * <ul>
 *   <li>Content must not exceed 512 KB.</li>
 *   <li>No {@code <script>} elements.</li>
 *   <li>No external URLs in {@code src} or {@code href} attributes (data: and relative paths allowed).</li>
 *   <li>No Thymeleaf attributes that reference external resources or layout fragments:
 *       {@code th:href}, {@code th:src}, {@code th:action}, {@code th:fragment},
 *       {@code th:replace}, {@code th:include}.</li>
 *   <li>No SpEL static-class access via {@code T(} expressions.</li>
 * </ul>
 */
@Component
public class TemplateValidator {

    private static final int MAX_BYTES = 512 * 1024;

    private static final List<String> BLOCKED_TH_ATTRS = List.of(
            "th:href", "th:src", "th:action", "th:fragment", "th:replace", "th:include",
            "data-th-href", "data-th-src", "data-th-action",
            "data-th-fragment", "data-th-replace", "data-th-include"
    );

    public void validate(String content) {
        if (content == null || content.isBlank()) {
            throw new TemplateValidationException("Template content must not be empty.");
        }
        if (content.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > MAX_BYTES) {
            throw new TemplateValidationException("Template exceeds maximum allowed size of 512 KB.");
        }
        if (content.contains("T(")) {
            throw new TemplateValidationException(
                    "Template contains forbidden SpEL static-class expression T(...).");
        }

        Document doc = Jsoup.parse(content);

        Elements scripts = doc.select("script");
        if (!scripts.isEmpty()) {
            throw new TemplateValidationException("Template must not contain <script> elements.");
        }

        for (String attr : BLOCKED_TH_ATTRS) {
            Elements found = doc.select("[" + attr + "]");
            if (!found.isEmpty()) {
                throw new TemplateValidationException(
                        "Template contains forbidden Thymeleaf attribute: " + attr + ".");
            }
        }

        checkExternalUrls(doc, "src");
        checkExternalUrls(doc, "href");
    }

    private void checkExternalUrls(Document doc, String attr) {
        for (Element el : doc.select("[" + attr + "]")) {
            String value = el.attr(attr).trim();
            if (isExternalUrl(value)) {
                throw new TemplateValidationException(
                        "Template contains a forbidden external URL in attribute '" + attr + "': " + value);
            }
        }
    }

    private boolean isExternalUrl(String value) {
        if (value.isEmpty()) return false;
        String lower = value.toLowerCase();
        // Allow relative paths and data URIs; block http/https/ftp/protocol-relative URLs
        return lower.startsWith("http://")
                || lower.startsWith("https://")
                || lower.startsWith("ftp://")
                || lower.startsWith("//");
    }
}
