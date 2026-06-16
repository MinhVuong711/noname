package rest;

import java.io.*;
import java.net.*;
import java.net.http.*;
import java.util.*;

public class restdata_trungvitruot {

    static final String EXAM_IP = "36.50.135.242";
    static final String STUDENT_CODE = "B22DCVT598";
    static final String Q_CODE = "F7nbJmDm"; // alias từ đề bài mới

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

        // BƯỚC 2: Parse JSON
        String body = getResponse.body();

        String requestId = extractValue(body, "requestId");
        System.out.println("requestId: " + requestId);

        // Lấy windowSize
        int windowSize = Integer.parseInt(extractValue(body, "windowSize"));
        System.out.println("windowSize: " + windowSize);

        // Lấy mảng values
        int startArr = body.indexOf('[');
        int endArr = body.indexOf(']');
        String arrStr = body.substring(startArr + 1, endArr);
        String[] parts = arrStr.split(",");
        int[] values = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            values[i] = Integer.parseInt(parts[i].trim());
        }
        System.out.println("values: " + Arrays.toString(values));

        // BƯỚC 3: Tính trung vị từng cửa sổ trượt kích thước windowSize
        List<String> medians = new ArrayList<>();

        for (int i = 0; i <= values.length - windowSize; i++) {
            // Lấy cửa sổ
            int[] window = Arrays.copyOfRange(values, i, i + windowSize);
            Arrays.sort(window);

            double median;
            if (windowSize % 2 == 1) {
                // Lẻ: lấy phần tử giữa
                median = window[windowSize / 2];
            } else {
                // Chẵn: trung bình 2 phần tử giữa
                median = (window[windowSize / 2 - 1] + window[windowSize / 2]) / 2.0;
            }

            medians.add(String.format("%.2f", median));
        }

        String answer = String.join(",", medians);
        System.out.println("answer: " + answer);

        // BƯỚC 4: POST submit
        String postUrl = "http://" + EXAM_IP + ":2230/api/rest/data/submit";

        String jsonBody = "{"
                + "\"studentCode\":\"" + STUDENT_CODE + "\","
                + "\"qCode\":\"" + Q_CODE + "\","
                + "\"requestId\":\"" + requestId + "\","
                + "\"answer\":\"" + answer + "\""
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