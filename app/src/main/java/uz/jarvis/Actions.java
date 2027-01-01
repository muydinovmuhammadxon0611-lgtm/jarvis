package uz.jarvis;

import android.Manifest;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract.CommonDataKinds.Phone;
import java.util.Locale;

public class Actions {
    // Aytadigan so'z -> telefon kontaktidagi nom
    static final String[][] CONTACTS = {
        {"mom", "Oyim"},
        {"dad", "Dadam"},
    };
    // Aytadigan so'z -> Telegram username (@ belgisisiz)
    static final String[][] TELEGRAM = {
        {"azamjon", ""},
    };

    static String alias(String[][] list, String word) {
        for (String[] p : list) if (p[0].equals(word)) return p[1];
        return "";
    }

    static boolean handle(MainActivity a, String c) {
        if (c.startsWith("call ") && !c.matches(".*[0-9]{3}.*")) {
            call(a, c.substring(5).replace("my ", "").trim());
            return true;
        }
        if (c.startsWith("message ")) {
            String[] part = c.substring(8).split(" ", 2);
            if (part.length < 2) a.say("Say message, a name, then the text");
            else telegram(a, part[0], part[1]);
            return true;
        }
        return false;
    }

    static void call(MainActivity a, String who) {
        if (a.checkSelfPermission(Manifest.permission.READ_CONTACTS) != 0) {
            a.say("Please allow contacts");
            return;
        }
        String name = alias(CONTACTS, who);
        if (name.isEmpty()) name = who;
        String want = name.toLowerCase(Locale.ROOT), number = null;
        try (Cursor k = a.getContentResolver().query(Phone.CONTENT_URI,
                new String[]{Phone.DISPLAY_NAME, Phone.NUMBER}, null, null, null)) {
            while (k != null && k.moveToNext()) {
                String n = String.valueOf(k.getString(0)).toLowerCase(Locale.ROOT);
                if (n.equals(want)) { number = k.getString(1); break; }
                if (number == null && n.contains(want)) number = k.getString(1);
            }
        }
        if (number == null) a.say("I cannot find " + who);
        else a.open(new Intent(Intent.ACTION_DIAL,
                Uri.parse("tel:" + Uri.encode(number))), "dialer");
    }

    static void telegram(MainActivity a, String who, String text) {
        String user = alias(TELEGRAM, who);
        Intent i;
        if (user.isEmpty()) {
            i = new Intent(Intent.ACTION_SEND).setType("text/plain")
                    .putExtra(Intent.EXTRA_TEXT, text);
        } else {
            i = new Intent(Intent.ACTION_VIEW, Uri.parse(
                    "tg://resolve?domain=" + user + "&text=" + Uri.encode(text)));
        }
        a.open(i.setPackage("org.telegram.messenger"), "Telegram");
    }
}
