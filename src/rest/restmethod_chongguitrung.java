package rest;
import java.io.*;
import java.net.*;
import java.net.http.*;
import java.util.*;

public class restmethod_chongguitrung {
    static final String EXAM_IP = "36.50.135.242";
    static final String STUDENT_CODE = "B22DCVT598";
    static final String Q_CODE = "l7BMAX90";

    public static void main(String[] args) throws Exception {
        HttpClient client = HttpClient.newHttpClient();

        // BƯỚC 1: GET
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
        System.out.println("requestId: " + requestId);

        // Lấy capacity
        int capacity = Integer.parseInt(extractValue(body, "capacity"));
        System.out.println("capacity: " + capacity);

        // Lấy mảng requests - parse từng object {id, key}
        int rqIdx = body.indexOf("\"requests\"");
        int rqStart = body.indexOf('[', rqIdx);
        int rqEnd = body.lastIndexOf(']');
        String rqStr = body.substring(rqStart + 1, rqEnd);

        List<String[]> requests = new ArrayList<>();
        int i = 0;
        while (i < rqStr.length()) {
            int objStart = rqStr.indexOf('{', i);
            if (objStart == -1) break;
            int objEnd = rqStr.indexOf('}', objStart);
            String obj = rqStr.substring(objStart + 1, objEnd);
            String id  = extractValue("{" + obj + "}", "id");
            String key = extractValue("{" + obj + "}", "key");
            requests.add(new String[]{id, key});
            i = objEnd + 1;
        }
        System.out.println("requests parsed: " + requests.size());

        // BƯỚC 2: LRU Cache - chỉ nhận request đầu tiên của mỗi key
        LinkedHashMap<String, String> cache = new LinkedHashMap<>(capacity, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
                return size() > capacity;
            }
        };

        List<String> accepted = new ArrayList<>();

        for (String[] req : requests) {
            String id  = req[0];
            String key = req[1];
            if (!cache.containsKey(key)) {
                cache.put(key, id);
                accepted.add(id);
            } else {
                cache.get(key); // cập nhật LRU order
            }
        }

        String answer = String.join(",", accepted);
        System.out.println("answer: " + answer);

        // BƯỚC 3: PUT
        String putUrl = "http://" + EXAM_IP + ":2230/api/rest/method/" + requestId;

        String jsonBody = "{"
                + "\"studentCode\":\"" + STUDENT_CODE + "\","
                + "\"qCode\":\"" + Q_CODE + "\","
                + "\"answer\":\"" + answer + "\""
                + "}";

        System.out.println("PUT body: " + jsonBody);

        HttpRequest putRequest = HttpRequest.newBuilder()
                .uri(URI.create(putUrl))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();

        HttpResponse<String> putResponse = client.send(putRequest,
                HttpResponse.BodyHandlers.ofString());

        System.out.println("PUT Response: " + putResponse.body());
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