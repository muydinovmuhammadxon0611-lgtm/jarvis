package uz.jarvis;

public class Custom {
    // {"aytadigan so'z", "1-buyruq", "2-buyruq", ...}
    static final String[][] COMMANDS = {
        {"study mode", "set a timer for 30 minutes", "pause music"},
        {"good morning", "what time", "battery"},
        {"good night", "set an alarm for 5 00 a m", "flashlight off"},
        {"fun time", "open instagram"},
    };

    static boolean handle(MainActivity a, String c) {
        java.util.List<String[]> all = new java.util.ArrayList<>();
        for (String line : Prefs.get(a).getString("commands", "").toLowerCase(java.util.Locale.US).split("\n")) {
            String[] part = line.split("=", 2);
            if (part.length == 2) all.add((part[0].trim() + ";" + part[1]).split("\\s*;\\s*"));
        }
        java.util.Collections.addAll(all, COMMANDS);
        for (String[] row : all) {
            if (!c.equals(row[0])) continue;
            for (int i = 1; i < row.length; i++) {
                String step = row[i];
                a.handler.postDelayed(() -> a.run("jarvis " + step), (i - 1) * 3000L);
            }
            return true;
        }
        return false;
    }
}
