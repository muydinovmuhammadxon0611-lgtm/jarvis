package uz.jarvis;

import android.app.AlertDialog;
import android.content.Context;
import android.widget.EditText;
import java.io.*;
import java.net.*;
import org.json.*;

public class Brain {
    static final String MODEL = "gemini-flash-latest";

    static JSONArray history = new JSONArray();

    static void askKey(MainActivity a) {
        EditText field = new EditText(a);
        field.setSingleLine(true);
        new AlertDialog.Builder(a)
                .setTitle("Gemini API key")
                .setView(field)
                .setPositiveButton("Save", (d, w) -> a.getSharedPreferences("jarvis", Context.MODE_PRIVATE)
                        .edit().putString("key", field.getText().toString().trim()).apply())
                .setNegativeButton("Cancel", null)
                .show();
    }

    static void ask(MainActivity a, String question) {
        String key = a.getSharedPreferences("jarvis", Context.MODE_PRIVATE).getString("key", "");
        if (key.isEmpty()) {
            a.say("Hold the screen and add your API key");
            return;
        }
        a.speaking = true;
        a.rec.cancel();
        a.view.setText("Thinking...");
        new Thread(() -> {
            String answer;
            try {
                answer = request(key, question);
            } catch (Exception e) {
                answer = "Sorry, I could not get an answer. " + e.getMessage();
            }
            String text = answer;
            a.runOnUiThread(() -> a.say(text));
        }).start();
    }

    static String request(String key, String question) throws Exception {
        JSONObject part = new JSONObject().put("text",
                                "Answer in plain English, two short sentences at most. " + question);
        while (history.length() >= 8) history.remove(0);
        JSONArray talk = new JSONArray(history.toString()).put(
                new JSONObject().put("role", "user").put("parts", new JSONArray().put(part)));
        JSONObject body = new JSONObject().put("contents", talk);
        HttpURLConnection h = (HttpURLConnection) new URL(
                "https://generativelanguage.googleapis.com/v1beta/models/"
                        + MODEL + ":generateContent").openConnection();
        h.setConnectTimeout(15000);
        h.setReadTimeout(30000);
        h.setDoOutput(true);
        h.setRequestProperty("Content-Type", "application/json");
        h.setRequestProperty("x-goog-api-key", key);
        try (OutputStream out = h.getOutputStream()) {
            out.write(body.toString().getBytes("UTF-8"));
        }
        if (h.getResponseCode() != 200) throw new IOException("Error " + h.getResponseCode());
        StringBuilder s = new StringBuilder();
        try (BufferedReader in = new BufferedReader(
                new InputStreamReader(h.getInputStream(), "UTF-8"))) {
            for (String line; (line = in.readLine()) != null; ) s.append(line);
        }
        String answer = new JSONObject(s.toString()).getJSONArray("candidates").getJSONObject(0)
                .getJSONObject("content").getJSONArray("parts").getJSONObject(0)
                .getString("text").replace("*", "");
        history.put(new JSONObject().put("role", "user").put("parts",
                new JSONArray().put(new JSONObject().put("text", question))));
        history.put(new JSONObject().put("role", "model").put("parts",
                new JSONArray().put(new JSONObject().put("text", answer))));
        return answer;
    }
}
