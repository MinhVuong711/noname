package rest;

import java.net.*;
import java.net.http.*;
import java.util.*;

public class rest_pathparameter_queryparameter {
    static final String EXAM_IP = "36.50.135.242";
    static final String STUDENT_CODE = "B22DCVT598";
    static final String Q_CODE = "jLK5jSP6";

    public static void main(String[] args) throws Exception {
        HttpClient client = HttpClient.newHttpClient();

        // BƯỚC 1: GET danh sách sản phẩm
        String getUrl = "http://" + EXAM_IP + ":2230/api/rest/path"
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

        String requestId = extractValue(body, "requestId");
        System.out.println("requestId: " + requestId);

        // Parse danh sách sản phẩm, lấy id đầu tiên trong "data"
        int dataIdx   = body.indexOf("\"data\"");
        int dataStart = body.indexOf('[', dataIdx);
        int dataEnd   = findClosingBracket(body, dataStart);
        String dataStr = body.substring(dataStart + 1, dataEnd);

        int objStart = dataStr.indexOf('{');
        int objEnd   = dataStr.indexOf('}', objStart);
        String firstObj = "{" + dataStr.substring(objStart + 1, objEnd) + "}";

        String productId = extractValue(firstObj, "id");
        System.out.println("productId chosen: " + productId);

        // BƯỚC 2: GET /api/rest/path/{productId} với query requestId & currency=USD
        String getUrl2 = "http://" + EXAM_IP + ":2230/api/rest/path/" + productId
                + "?studentCode=" + STUDENT_CODE
                + "&qCode=" + Q_CODE
                + "&requestId=" + requestId
                + "&currency=USD";

        System.out.println("GET2 url: " + getUrl2);

        HttpRequest getRequest2 = HttpRequest.newBuilder()
                .uri(URI.create(getUrl2))
                .GET()
                .build();

        HttpResponse<String> getResponse2 = client.send(getRequest2,
                HttpResponse.BodyHandlers.ofString());

        System.out.println("GET2 Response: " + getResponse2.body());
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