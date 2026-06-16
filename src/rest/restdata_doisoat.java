package rest;

import java.io.*;
import java.net.*;
import java.net.http.*;

public class restdata_doisoat{

    static final String EXAM_IP = "36.50.135.242";
    static final String STUDENT_CODE = "B22DCVT598";
    static final String Q_CODE = "toXrWg8h"; // alias từ đề bài mới

    public static void main(String[] args) throws Exception {
        HttpClient client = HttpClient.newHttpClient();

        // BƯỚC 1: GET để lấy data
        String getUrl = "http://" + EXAM_IP + ":2230/api/rest/data"
                      + "?studentCode=" + STUDENT_CODE
                      + "&qCode=" + Q_CODE;

        HttpRequest getRequest = HttpRequest.newBuilder()
                .uri(URI.create(getUrl))
                .GET()
                .build();

        HttpResponse<String> getResponse = client.send(getRequest,
                HttpResponse.BodyHandlers.ofString());

        System.out.println("GET Response: " + getResponse.body());

        // BƯỚC 2: Parse JSON - lấy requestId và mảng data
        String body = getResponse.body();

        String requestId = extractValue(body, "requestId");
        System.out.println("requestId: " + requestId);

        // Lấy mảng transactions [...] 
        int startArr = body.indexOf('[');
        int endArr = body.lastIndexOf(']');
        String arrStr = body.substring(startArr + 1, endArr);

        // BƯỚC 3: Tính capturedTotal, refundedTotal, failedCount
        double capturedTotal = 0;
        double refundedTotal = 0;
        int failedCount = 0;

        // Tách từng object {...} trong mảng
        int i = 0;
        while (i < arrStr.length()) {
            int objStart = arrStr.indexOf('{', i);
            if (objStart == -1) break;
            int objEnd = arrStr.indexOf('}', objStart);
            String obj = arrStr.substring(objStart, objEnd + 1);

            String status = extractValue(obj, "status");
            String amountStr = extractValue(obj, "amount");
            double amount = Double.parseDouble(amountStr);

            if ("CAPTURED".equals(status)) {
                capturedTotal += amount;
            } else if ("REFUNDED".equals(status)) {
                refundedTotal += amount;
            } else if ("FAILED".equals(status)) {
                failedCount++;
            }

            i = objEnd + 1;
        }

        double netTotal = capturedTotal - refundedTotal;

        // Làm tròn 2 chữ số thập phân
        capturedTotal = Math.round(capturedTotal * 100.0) / 100.0;
        refundedTotal = Math.round(refundedTotal * 100.0) / 100.0;
        netTotal      = Math.round(netTotal * 100.0) / 100.0;

        System.out.println("capturedTotal: " + capturedTotal);
        System.out.println("refundedTotal: " + refundedTotal);
        System.out.println("netTotal: " + netTotal);
        System.out.println("failedCount: " + failedCount);

        // BƯỚC 4: POST submit kết quả
        String postUrl = "http://" + EXAM_IP + ":2230/api/rest/data/submit";

        String answerJson = "{"
                + "\"capturedTotal\":" + String.format("%.2f", capturedTotal) + ","
                + "\"refundedTotal\":" + String.format("%.2f", refundedTotal) + ","
                + "\"netTotal\":"      + String.format("%.2f", netTotal)      + ","
                + "\"failedCount\":"   + failedCount
                + "}";

        String jsonBody = "{"
                + "\"studentCode\":\"" + STUDENT_CODE + "\","
                + "\"qCode\":\"" + Q_CODE + "\","
                + "\"requestId\":\"" + requestId + "\","
                + "\"answer\":" + answerJson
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