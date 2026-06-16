package rest;

import java.io.*;
import java.net.*;
import java.net.http.*;
import java.util.*;

public class restcharacter_timmautronglogbangKMP {

    static final String EXAM_IP = "36.50.135.242";
    static final String STUDENT_CODE = "B22DCVT598";
    static final String Q_CODE = "1iwL97XH";

    public static void main(String[] args) throws Exception {
        HttpClient client = HttpClient.newHttpClient();

        // BƯỚC 1: GET
        String getUrl = "http://" + EXAM_IP + ":2230/api/rest/character"
                      + "?studentCode=" + STUDENT_CODE
                      + "&qCode=" + Q_CODE;

        HttpRequest getRequest = HttpRequest.newBuilder()
                .uri(URI.create(getUrl))
                .GET()
                .build();

        HttpResponse<String> getResponse = client.send(getRequest,
                HttpResponse.BodyHandlers.ofString());

        System.out.println("GET Response: " + getResponse.body());

        String body = getResponse.body();
        String requestId = extractValue(body, "requestId");
        System.out.println("requestId: " + requestId);

        String text    = extractValue(body, "text");
        String pattern = extractValue(body, "pattern");
        System.out.println("text: " + text);
        System.out.println("pattern: " + pattern);

        // BƯỚC 2: KMP search - tìm vị trí xuất hiện đầu tiên (0-indexed)
        int pos = kmpSearch(text, pattern);
        System.out.println("answer (pos): " + pos);

        // BƯỚC 3: POST submit
        String postUrl = "http://" + EXAM_IP + ":2230/api/rest/character/submit";

        String jsonBody = "{"
                + "\"studentCode\":\"" + STUDENT_CODE + "\","
                + "\"qCode\":\"" + Q_CODE + "\","
                + "\"requestId\":\"" + requestId + "\","
                + "\"answer\":" + pos
                + "}";

        System.out.println("POST body: " + jsonBody);

        HttpRequest postRequest = HttpRequest.newBuilder()
                .uri(URI.create(postUrl))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();

        HttpResponse<String> postResponse = client.send(postRequest,
                HttpResponse.BodyHandlers.ofString());

        System.out.println("POST Response: " + postResponse.body());
    }

    // KMP: trả về index đầu tiên tìm thấy pattern trong text, -1 nếu không có
    static int kmpSearch(String text, String pattern) {
        int n = text.length();
        int m = pattern.length();
        if (m == 0) return 0;

        // Xây dựng bảng failure (lps)
        int[] lps = buildLPS(pattern);

        int i = 0; // index text
        int j = 0; // index pattern

        while (i < n) {
            if (text.charAt(i) == pattern.charAt(j)) {
                i++;
                j++;
                if (j == m) {
                    return i - j; // tìm thấy
                }
            } else {
                if (j != 0) {
                    j = lps[j - 1];
                } else {
                    i++;
                }
            }
        }
        return -1; // không tìm thấy
    }

    static int[] buildLPS(String pattern) {
        int m = pattern.length();
        int[] lps = new int[m];
        int len = 0;
        int i = 1;
        while (i < m) {
            if (pattern.charAt(i) == pattern.charAt(len)) {
                len++;
                lps[i] = len;
                i++;
            } else {
                if (len != 0) {
                    len = lps[len - 1];
                } else {
                    lps[i] = 0;
                    i++;
                }
            }
        }
        return lps;
    }

    static String extractValue(String json, String key) {
        String search = "\"" + key + "\"";
        int idx = json.indexOf(search);
        if (idx == -1) return "";
        int colon = json.indexOf(':', idx);
        int start = colon + 1;
        while (start < json.length() && json.charAt(start) == ' ') start++;
        if (json.charAt(start) == '"') {
            int end = json.indexOf('"', start + 1);
            return json.substring(start + 1, end);
        } else {
            int end = start;
            while (end < json.length() && json.charAt(end) != ',' && json.charAt(end) != '}') end++;
            return json.substring(start, end).trim();
        }
    }
}