package com.example.goldprice.config;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.regex.Pattern;
import org.springframework.context.annotation.Configuration;
import org.springframework.format.FormatterRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class StrictDateWebConfiguration implements WebMvcConfigurer {

    private static final Pattern EXACT_DATE_PATTERN = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");
    private static final DateTimeFormatter STRICT_DATE_FORMATTER = DateTimeFormatter
            .ofPattern("uuuu-MM-dd")
            .withResolverStyle(ResolverStyle.STRICT);

    @Override
    public void addFormatters(FormatterRegistry registry) {
        registry.addConverter(String.class, LocalDate.class, this::parseStrictLocalDate);
    }

    private LocalDate parseStrictLocalDate(String source) {
        if (!EXACT_DATE_PATTERN.matcher(source).matches()) {
            throw new IllegalArgumentException("date must use yyyy-MM-dd format");
        }

        try {
            return LocalDate.parse(source, STRICT_DATE_FORMATTER);
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("date must be a valid calendar date", exception);
        }
    }
}
