package dev.murilo.trending;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Locale;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Repository(@JsonProperty("full_name") String fullName,
                         String description,
                         @JsonProperty("stargazers_count") int stars,
                         String language,
                         @JsonProperty("html_url") String htmlUrl
) {
    public String format() {
        return format(System.console() != null);
    }

    public String format(boolean ansiColor) {
        String lang = (language != null && !language.isBlank()) ? language : "N/A";
        String desc = formatDescription();

        String star = ansiColor ? "\u001B[33m★\u001B[0m" : "★";

        return String.format(
                Locale.ROOT,
                "%s %,d | %s (%s)%n   %s%n   %s",
                star, stars, fullName, lang, desc, htmlUrl
        );
    }

    private String formatDescription() {
        if (description == null || description.isBlank()) {
            return "Sem descrição";
        }
        String cleanDesc = description.replace("\r", " ").replace("\n", " ").strip();

        int maxLength = 100;
        if (cleanDesc.length() > maxLength) {
            return cleanDesc.substring(0, maxLength) + "...";
        }
        return cleanDesc;
    }




}
