package rest;

import java.io.*;
import java.net.*;
import java.net.http.*;
import java.util.*;

public class restmethod_sapxepchuoi {
    static final String EXAM_IP = "36.50.135.242";
    static final String STUDENT_CODE = "B22DCVT598";
    static final String Q_CODE = "kmthTM8f";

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

        // Lấy mảng tasks ["T1","T2",...]
        int tkIdx = body.indexOf("\"tasks\"");
        int tkStart = body.indexOf('[', tkIdx);
        int tkEnd = body.indexOf(']', tkStart);
        String tkStr = body.substring(tkStart + 1, tkEnd);

        List<String> tasks = new ArrayList<>();
        for (String t : tkStr.split(",")) {
            String task = t.trim().replace("\"", "");
            if (!task.isEmpty()) tasks.add(task);
        }
        System.out.println("tasks: " + tasks);

        // Lấy mảng deps [{from,to},{...},...]
        // deps: A->B nghĩa là A phải trước B (from phải trước to)
        int dpIdx = body.indexOf("\"deps\"");
        int dpStart = body.indexOf('[', dpIdx);
        int dpEnd = body.lastIndexOf(']');
        String dpStr = body.substring(dpStart + 1, dpEnd);

        // Build đồ thị: adjacency list và in-degree
        Map<String, List<String>> graph = new HashMap<>();
        Map<String, Integer> inDegree = new HashMap<>();

        for (String t : tasks) {
            graph.put(t, new ArrayList<>());
            inDegree.put(t, 0);
        }

        int i = 0;
        while (i < dpStr.length()) {
            int objStart = dpStr.indexOf('{', i);
            if (objStart == -1) break;
            int objEnd = dpStr.indexOf('}', objStart);
            String obj = dpStr.substring(objStart + 1, objEnd);

            String from = extractValue("{" + obj + "}", "from");
            String to   = extractValue("{" + obj + "}", "to");

            if (!from.isEmpty() && !to.isEmpty()) {
                graph.get(from).add(to);
                inDegree.put(to, inDegree.get(to) + 1);
            }
            i = objEnd + 1;
        }

        System.out.println("graph: " + graph);
        System.out.println("inDegree: " + inDegree);

        // BƯỚC 2: Kahn's Algorithm - Topological Sort
        // Dùng PriorityQueue để ưu tiên thứ tự từ điển khi in-degree bằng nhau
        PriorityQueue<String> queue = new PriorityQueue<>();
        for (String t : tasks) {
            if (inDegree.get(t) == 0) {
                queue.add(t);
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