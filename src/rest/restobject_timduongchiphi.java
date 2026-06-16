package rest;

import java.net.*;
import java.net.http.*;
import java.util.*;

public class restobject_timduongchiphi {
    static final String EXAM_IP = "36.50.135.242";
    static final String STUDENT_CODE = "B22DCVT598";
    static final String Q_CODE = "JMZBRE1j";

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

        String requestId = extractValue(body, "requestId");
        String start = extractValue(body, "start");
        String end   = extractValue(body, "end");
        System.out.println("requestId=" + requestId + " start=" + start + " end=" + end);

        // Parse nodes array
        int nodesIdx   = body.indexOf("\"nodes\"");
        int nodesStart = body.indexOf('[', nodesIdx);
        int nodesEnd   = findClosingBracket(body, nodesStart);
        String nodesStr = body.substring(nodesStart + 1, nodesEnd);

        List<String> nodeIds = new ArrayList<>();
        int i = 0;
        while (i < nodesStr.length()) {
            // nodes có thể là array string ["N1","N2",...] hoặc array object [{"id":"N1"},...]
            int quoteStart = nodesStr.indexOf('"', i);
            if (quoteStart == -1) break;
            int quoteEnd = nodesStr.indexOf('"', quoteStart + 1);
            String val = nodesStr.substring(quoteStart + 1, quoteEnd);
            if (!val.equals("id")) { // nếu không phải key "id" thì là giá trị node
                if (!nodeIds.contains(val)) nodeIds.add(val);
            }
            i = quoteEnd + 1;
        }
        System.out.println("nodes=" + nodeIds);

        // Parse edges array: {from, to, weight} hoặc {from, to, cost}
        int edgesIdx   = body.indexOf("\"edges\"");
        int edgesStart = body.indexOf('[', edgesIdx);
        int edgesEnd   = findClosingBracket(body, edgesStart);
        String edgesStr = body.substring(edgesStart + 1, edgesEnd);

        Map<String, List<int[]>> graphIdx = new HashMap<>(); // dùng index node để build map
        Map<String, List<Object[]>> graph = new HashMap<>(); // node -> list of [to, weight]
        for (String n : nodeIds) graph.put(n, new ArrayList<>());

        i = 0;
        while (i < edgesStr.length()) {
            int objStart = edgesStr.indexOf('{', i);
            if (objStart == -1) break;
            int objEnd = edgesStr.indexOf('}', objStart);
            String obj = "{" + edgesStr.substring(objStart + 1, objEnd) + "}";

            String from = extractValue(obj, "from");
            String to   = extractValue(obj, "to");
            String wStr = extractValue(obj, "weight");
            if (wStr.isEmpty()) wStr = extractValue(obj, "cost");
            int weight = Integer.parseInt(wStr);

            System.out.println("Edge: " + from + " -> " + to + " (w=" + weight + ")");

            graph.computeIfAbsent(from, k -> new ArrayList<>()).add(new Object[]{to, weight});
            // Đảm bảo các node xuất hiện trong edges cũng được khởi tạo
            graph.putIfAbsent(to, new ArrayList<>());

            i = objEnd + 1;
        }

        // BƯỚC 2: Dijkstra
        Map<String, Integer> dist = new HashMap<>();
        Map<String, String> prev = new HashMap<>();
        for (String n : graph.keySet()) dist.put(n, Integer.MAX_VALUE);
        dist.put(start, 0);

        PriorityQueue<String> pq = new PriorityQueue<>((a, b) -> dist.get(a) - dist.get(b));
        pq.add(start);
        Set<String> visited = new HashSet<>();

        while (!pq.isEmpty()) {
            String curr = pq.poll();
            if (visited.contains(curr)) continue;
            visited.add(curr);

            for (Object[] edge : graph.getOrDefault(curr, new ArrayList<>())) {
                String to = (String) edge[0];
                int weight = (int) edge[1];
                int newDist = dist.get(curr) + weight;
                if (newDist < dist.getOrDefault(to, Integer.MAX_VALUE)) {
                    dist.put(to, newDist);
                    prev.put(to, curr);
                    pq.add(to);
                }
            }
        }

        // Truy vết đường đi
        List<String> path = new ArrayList<>();
        String curr = end;
        while (curr != null) {
            path.add(curr);
            curr = prev.get(curr);
        }
        Collections.reverse(path);

        int totalCost = dist.get(end);
        String pathStr = String.join("->", path);

        System.out.println("shortest path: " + pathStr + " cost=" + totalCost);

        // Format: "17|N1->N3->N5"
        String answer = totalCost + "|" + pathStr;
        System.out.println("answer: " + answer);

        // BƯỚC 3: POST
        String postUrl = "http://" + EXAM_IP + ":2230/api/rest/object/submit";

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