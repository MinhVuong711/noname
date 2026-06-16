package rest;

import java.io.*;
import java.net.*;
import java.net.http.*;
import java.util.*;

public class restmethod_giaiquyetphuthuoc {
    static final String EXAM_IP = "36.50.135.242";
    static final String STUDENT_CODE = "B22DCVT598";
    static final String Q_CODE = "CtN5pjye";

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

        // Lấy mảng modules [{id, version}, ...]
        int mkIdx = body.indexOf("\"modules\"");
        int mkStart = body.indexOf('[', mkIdx);
        int mkEnd = findClosingBracket(body, mkStart);
        String mkStr = body.substring(mkStart + 1, mkEnd);

        Map<String, Integer> versionMap = new HashMap<>();
        List<String> moduleIds = new ArrayList<>();

        int i = 0;
        while (i < mkStr.length()) {
            int objStart = mkStr.indexOf('{', i);
            if (objStart == -1) break;
            int objEnd = mkStr.indexOf('}', objStart);
            String obj = mkStr.substring(objStart + 1, objEnd);
            String id     = extractValue("{" + obj + "}", "id");
            String verStr = extractValue("{" + obj + "}", "version");
            if (!id.isEmpty()) {
                versionMap.put(id, Integer.parseInt(verStr));
                moduleIds.add(id);
            }
            i = objEnd + 1;
        }
        System.out.println("modules: " + versionMap);

        // Lấy mảng deps [{before, after}, ...]
        int dpIdx = body.indexOf("\"deps\"");
        int dpStart = body.indexOf('[', dpIdx);
        int dpEnd = findClosingBracket(body, dpStart);
        String dpStr = body.substring(dpStart + 1, dpEnd);

        Map<String, List<String>> graph = new HashMap<>();
        Map<String, Integer> inDegree = new HashMap<>();

        for (String id : moduleIds) {
            graph.put(id, new ArrayList<>());
            inDegree.put(id, 0);
        }

        i = 0;
        while (i < dpStr.length()) {
            int objStart = dpStr.indexOf('{', i);
            if (objStart == -1) break;
            int objEnd = dpStr.indexOf('}', objStart);
            String obj = dpStr.substring(objStart + 1, objEnd);
            // ✅ SỬA: dùng "before" và "after" thay vì "from" và "to"
            String before = extractValue("{" + obj + "}", "before");
            String after  = extractValue("{" + obj + "}", "after");
            if (!before.isEmpty() && !after.isEmpty()) {
                graph.get(before).add(after);
                inDegree.put(after, inDegree.get(after) + 1);
            }
            i = objEnd + 1;
        }

        // BƯỚC 2: Kahn - ưu tiên version cao hơn, nếu bằng thì theo tên tăng dần
        PriorityQueue<String> queue = new PriorityQueue<>((a, b) -> {
            int vDiff = versionMap.get(b) - versionMap.get(a); // version cao hơn trước
            if (vDiff != 0) return vDiff;
            return a.compareTo(b); // ✅ SỬA: cùng version thì sort theo tên
        });

        for (String id : moduleIds) {
            if (inDegree.get(id) == 0) {
                queue.add(id);
            }
        }

        List<String> result = new ArrayList<>();
        while (!queue.isEmpty()) {
            String curr = queue.poll();
            result.add(curr);
            for (String neighbor : graph.get(curr)) {
                inDegree.put(neighbor, inDegree.get(neighbor) - 1);
                if (inDegree.get(neighbor) == 0) {
                    queue.add(neighbor);
                }
            }
        }

        String answer = String.join(",", result);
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