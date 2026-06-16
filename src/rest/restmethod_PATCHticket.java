package rest;

import java.io.*;
import java.net.*;
import java.net.http.*;

public class restmethod_PATCHticket {
    static final String EXAM_IP = "36.50.135.242";
    static final String STUDENT_CODE = "B22DCVT598";
    static final String Q_CODE = "TNXeMbKd";
    public static void main(String[] args) throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        // BƯỚC 1: GET để lấy ticket
        String getUrl = "http://" + EXAM_IP + ":2230/api/rest/method"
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
        String ticketId  = extractValue(body, "ticketId");
        String etag      = extractEtag(body);
        System.out.println("requestId: " + requestId);
        System.out.println("ticketId: " + ticketId);
        System.out.println("etag: " + etag);
        // BƯỚC 2: PATCH với header If-Match = etag
        String patchUrl = "http://" + EXAM_IP + ":2230/api/rest/method/" + requestId;
        String jsonBody = "{"
                + "\"studentCode\":\"" + STUDENT_CODE + "\","
                + "\"qCode\":\"" + Q_CODE + "\","
                + "\"answer\":{\"status\":\"RESOLVED\"}"
                + "}";
        System.out.println("PATCH URL: " + patchUrl);
        System.out.println("PATCH body: " + jsonBody);
        HttpRequest patchRequest = HttpRequest.newBuilder()
                .uri(URI.create(patchUrl))
                .header("Content-Type", "application/json")
                .header("If-Match", etag)
                .method("PATCH", HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();
        HttpResponse<String> patchResponse = client.send(patchRequest,
                HttpResponse.BodyHandlers.ofString());
        System.out.println("PATCH Response: " + patchResponse.body());
    }
    // Hàm riêng cho etag vì có dạng W/"ticket-xxx" chứa ký tự escape
    static String extractEtag(String json) {
        String key = "\"etag\":\"";
        int start = json.indexOf(key);
        if (start == -1) return "";
        start += key.length();
        StringBuilder sb = new StringBuilder();
        while (start < json.length()) {
            char c = json.charAt(start);
            if (c == '\\' && start + 1 < json.length()) {
                sb.append(json.charAt(start + 1));
                start += 2;
            } else if (c == '"') {
                break;
            } else {
                sb.append(c);
                start++;
            }
        }
        return sb.toString();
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