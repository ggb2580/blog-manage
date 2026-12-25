package com.blog.utils;

import lombok.Data;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class FrontMatterParser {

    private static final Pattern FRONT_MATTER_PATTERN =
            Pattern.compile("^---\\s*\\n(.*?)\\n---\\s*\\n(.*)", Pattern.DOTALL);

    @Data
    public static class ParsedResult {
        private String title;
        private List<String> tags = new ArrayList<>();
        private String category;
        private String date;
        private String content;

        public String getFirstHeading() {
            Pattern h1 = Pattern.compile("^#\\s+(.+)", Pattern.MULTILINE);
            Matcher m = h1.matcher(content);
            return m.find() ? m.group(1).trim() : null;
        }
    }

    public static ParsedResult parse(String raw) {
        ParsedResult result = new ParsedResult();
        Matcher matcher = FRONT_MATTER_PATTERN.matcher(raw);

        if (matcher.find()) {
            String yaml = matcher.group(1);
            result.setContent(matcher.group(2).trim());

            for (String line : yaml.split("\\n")) {
                line = line.trim();
                if (line.startsWith("title:")) {
                    result.setTitle(extractValue(line));
                } else if (line.startsWith("date:")) {
                    result.setDate(extractValue(line));
                } else if (line.startsWith("category:") || line.startsWith("categories:")) {
                    result.setCategory(extractValue(line));
                } else if (line.startsWith("tags:")) {
                    result.setTags(extractList(yaml, line));
                }
            }
        } else {
            result.setContent(raw.trim());
        }

        // Fallback: use first # heading as title
        if (result.getTitle() == null || result.getTitle().isBlank()) {
            result.setTitle(result.getFirstHeading());
        }

        return result;
    }

    private static String extractValue(String line) {
        int colon = line.indexOf(':');
        if (colon == -1) return "";
        String val = line.substring(colon + 1).trim();
        // Remove quotes
        if (val.startsWith("\"") && val.endsWith("\"")) val = val.substring(1, val.length() - 1);
        if (val.startsWith("'") && val.endsWith("'")) val = val.substring(1, val.length() - 1);
        return val;
    }

    private static List<String> extractList(String yaml, String currentLine) {
        List<String> list = new ArrayList<>();
        // Inline format: tags: [tag1, tag2]（缺少右括号时不再抛越界异常）
        if (currentLine.contains("[")) {
            int start = currentLine.indexOf('[') + 1;
            int end = currentLine.indexOf(']');
            String inner = end > start ? currentLine.substring(start, end) : currentLine.substring(start);
            for (String s : inner.split(",")) {
                String tag = s.trim().replaceAll("[\"']", "");
                if (!tag.isEmpty()) list.add(tag);
            }
            return list;
        }
        // List format: tags:\n  - tag1\n  - tag2
        // 仅扫描 tags 段内的 "- xxx"，避免把其他 YAML 数组（如 categories）误当作标签
        boolean inTags = false;
        for (String line : yaml.split("\\n")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("tags:")) {
                inTags = true;
                continue;
            }
            if (!inTags) continue;
            if (trimmed.startsWith("- ")) {
                String tag = trimmed.substring(2).trim().replaceAll("[\"']", "");
                if (!tag.isEmpty()) list.add(tag);
            } else if (!trimmed.isEmpty()) {
                break;
            }
        }
        return list;
    }
}
