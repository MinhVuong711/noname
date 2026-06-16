package rest;

import java.net.*;
import java.net.http.*;
import java.util.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public class restheader_ChukiHMACrequest {
    static final String EXAM_IP = "36.50.135.242";
    static final String STUDENT_CODE = "B22DCVT598";
    static final String Q_CODE = "ELoxNUo9";

    public static void main(String[] args) throws Exception {
        HttpClient client = HttpClient.newHttpClient();

        // BƯỚC 1: GET
        String getUrl = "http://" + EXAM_IP + ":2230/api/rest/header"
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

        String requestId  = extractValue(body, "requestId");
        String nonce      = extractValue(body, "nonce");
        String signingKey = extractValue(body, "signingKey");
        System.out.println("requestId=" + requestId + " nonce=" + nonce + " signingKey=" + signingKey);

        // Parse events array (array string ["event1","event2",...])
        int eventsIdx   = body.indexOf("\"events\"");
        int eventsStart = body.indexOf('[', eventsIdx);
        int eventsEnd   = findClosingBracket(body, eventsStart);
        String eventsStr = body.substring(eventsStart + 1, eventsEnd);

        List<String> events = new ArrayList<>();
        int i = 0;
        while (i < eventsStr.length()) {
            int qStart = eventsStr.indexOf('"', i);
            if (qStart == -1) break;
            int qEnd = eventsStr.indexOf('"', qStart + 1);
            events.add(eventsStr.substring(qStart + 1, qEnd));
            i = qEnd + 1;
        }
        System.out.println("events=" + events);

        // BƯỚC 2: Tạo payload: nonce:event1|event2|...:STUDENT_CODE_UPPER
        String eventsJoined = String.join("|", events);
        String studentCodeUpper = STUDENT_CODE.toUpperCase();
        String payload = nonce + ":" + eventsJoined + ":" + studentCodeUpper;
        System.out.println("payload=" + payload);

        // Tính HMAC-SHA256 bằng signingKey, kết quả hex
        String signature = hmacSha256Hex(signingKey, payload);
        System.out.println("X-Signature=" + signature);

        // BƯỚC 3: POST kèm header X-Signature
        String postUrl = "http://" + EXAM_IP + ":2230/api/rest/header/submit";

        String jsonBody = "{"
                + "\"studentCode\":\"" + STUDENT_CODE + "\","
                + "\"qCode\":\"" + Q_CODE + "\","
                + "\"requestId\":\"" + requestId + "\""
                + "}";

        System.out.println("POST body: " + jsonBody);

        HttpRequest postRequest = HttpRequest.newBuilder()
                .uri(URI.create(postUrl))
                .header("Content-Type", "application/json")
                .header("X-Signature", signature)
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();

        HttpResponse<String> postResponse = client.send(postRequest,
                HttpResponse.BodyHandlers.ofString());

        System.out.println("POST Response: " + postResponse.body());
    }

    static String hmacSha256Hex(String key, String data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        SecretKeySpec secretKey = new SecretKeySpec(key.getBytes("UTF-8"), "HmacSHA256");
        mac.init(secretKey);
        byte[] hmacBytes = mac.doFinal(data.getBytes("UTF-8"));

        StringBuilder hex = new StringBuilder();
        for (byte b : hmacBytes) {
            hex.append(String.format("%02x", b));
        }
        return hex.toString();
    }

    static int findClosingBracket(String s, int start) {
        int depth = 0;
        for (int j = start; j < s.length(); j++) {
            if (s.charAt(j) == '[') depth++;
            else if (s.charAt(j) == ']') {
                depth--;
                if (depth == 0) return j;
            }
        }
        return s.length() - 1;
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