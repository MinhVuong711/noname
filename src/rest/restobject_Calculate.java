package rest;

import java.net.*;
import java.net.http.*;

public class restobject_Calculate {
    static final String EXAM_IP = "36.50.135.242";
    static final String STUDENT_CODE = "B22DCVT598";
    static final String Q_CODE = "A1mmlPWj";

    public static void main(String[] args) throws Exception {
        HttpClient client = HttpClient.newHttpClient();

        // BƯỚC 1: GET
        String getUrl = "http://" + EXAM_IP + ":2230/api/rest/object"
                + "?studentCode=" + STUDENT_CODE
                + "&qCode=" + Q_CODE;

        HttpRequest getRequest = HttpRequest.newBuilder()
                .uri(URI.create(getUrl))
                .GET()
                .build();

        HttpResponse<String> getResponse = client.send(getRequest,
                HttpResponse.BodyHandlers.ofString());

        String body = getResponse.body();
        System.out.println("GET Response: " + body);

        // Parse requestId
        String requestId = extractValue(body, "requestId");
        System.out.println("requestId: " + requestId);

        // Parse data fields
        double price    = Double.parseDouble(extractValue(body, "price"));
        double taxRate  = Double.parseDouble(extractValue(body, "taxRate"));
        double discount = Double.parseDouble(extractValue(body, "discount"));

        System.out.println("price=" + price + ", taxRate=" + taxRate + ", discount=" + discount);

        // BƯỚC 2: Tính finalPrice
        double finalPrice = price * (1 + taxRate / 100.0) * (1 - discount / 100.0);
        // Làm tròn 2 chữ số thập phân
        finalPrice = Math.round(finalPrice * 100.0) / 100.0;
        System.out.println("finalPrice: " + finalPrice);

        // BƯỚC 3: POST /api/rest/object/submit
        String postUrl = "http://" + EXAM_IP + ":2230/api/rest/object/submit";

        String jsonBody = "{"
                + "\"studentCode\":\"" + STUDENT_CODE + "\","
                + "\"qCode\":\"" + Q_CODE + "\","
                + "\"requestId\":\"" + requestId + "\","
                + "\"answer\":{\"finalPrice\":" + finalPrice + "}"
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