package rest;

import java.net.*;
import java.net.http.*;

public class restobject_chonbaogiatoiuu {
    static final String EXAM_IP = "36.50.135.242";
    static final String STUDENT_CODE = "B22DCVT598";
    static final String Q_CODE = "526rQjeF";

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

        String requestId  = extractValue(body, "requestId");
        double weightKg   = Double.parseDouble(extractValue(body, "weightKg"));
        double maxEtaDays = Double.parseDouble(extractValue(body, "maxEtaDays"));
        System.out.println("requestId=" + requestId + " weightKg=" + weightKg + " maxEtaDays=" + maxEtaDays);

        // Parse quotes array
        int quotesIdx   = body.indexOf("\"quotes\"");
        int quotesStart = body.indexOf('[', quotesIdx);
        int quotesEnd   = findClosingBracket(body, quotesStart);
        String quotesStr = body.substring(quotesStart + 1, quotesEnd);

        String bestCarrier    = "";
        double bestTotalFee   = Double.MAX_VALUE;
        double bestReliability = -1;
        double bestEtaDays    = 0;

        int i = 0;
        while (i < quotesStr.length()) {
            int objStart = quotesStr.indexOf('{', i);
            if (objStart == -1) break;
            int objEnd = quotesStr.indexOf('}', objStart);
            String obj = "{" + quotesStr.substring(objStart + 1, objEnd) + "}";

            String carrier     = extractValue(obj, "carrier");
            double baseFee     = Double.parseDouble(extractValue(obj, "baseFee"));
            double perKgFee    = Double.parseDouble(extractValue(obj, "perKgFee"));
            double etaDays     = Double.parseDouble(extractValue(obj, "etaDays"));
            double reliability = Double.parseDouble(extractValue(obj, "reliability"));

            System.out.println("Quote: " + carrier + " eta=" + etaDays + " reliability=" + reliability);

            if (etaDays <= maxEtaDays) {
                double totalFee = Math.round((baseFee + weightKg * perKgFee) * 100.0) / 100.0;

                if (totalFee < bestTotalFee
                        || (totalFee == bestTotalFee && reliability > bestReliability)) {
                    bestTotalFee    = totalFee;
                    bestCarrier     = carrier;
                    bestReliability = reliability;
                    bestEtaDays     = etaDays;
                }
            }
            i = objEnd + 1;
        }

        // Format: "C2|12.50|3" (etaDays là int nếu không có phần thập phân)
        String etaDaysStr = (bestEtaDays == (int) bestEtaDays)
                ? String.valueOf((int) bestEtaDays)
                : String.valueOf(bestEtaDays);

        String answer = bestCarrier + "|" + bestTotalFee + "|" + etaDaysStr;
        System.out.println("answer: " + answer);

        // BƯỚC 2: POST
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