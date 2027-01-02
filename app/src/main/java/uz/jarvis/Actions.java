package uz.jarvis;

import android.Manifest;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract.CommonDataKinds.Phone;
import java.util.Locale;

public class Actions {
    // Kontaktlar telefondan o'qiladi, bu yerga yozish shart emas
    static final String[][] CONTACTS = {};
    static final String[][] TELEGRAM = {};

    static String alias(String[][] list, String word) {
        for (String[] p : list) if (p[0].equals(word)) return p[1];
        return "";
    }

    // tasdiq kutayotgan xabar
    static String waiting;
    static long until;

    static boolean handle(MainActivity a, String c) {
        if (waiting != null) {
            String message = waiting;
            waiting = null;
            if (android.os.SystemClock.elapsedRealtime() < until) {
                if (c.matches("(yes|yeah|yep|ok|okay|send|send it|confirm)( please)?")) {
                    send(a, message);
                    return true;
                }
                if (c.matches("(no|nope|cancel|stop)( thanks)?")) {
                    a.say("Cancelled");
                    return true;
                }
            }
        }
        String sum = Calc.answer(c);
        if (sum != null) {
            a.say(sum);
            return true;
        }
        if (c.startsWith("youtube ")) {
            search(a, "youtube", c.substring(8));
            return true;
        }
        if (c.startsWith("search ") && c.contains(" for ")) {
            String[] part = c.substring(7).split(" for ", 2);
            search(a, part[0], part[1]);
            return true;
        }
        if (c.matches("(text|message|send) .*")) {
            send(a, c);
            return true;
        }
        if (c.startsWith("call ") && !c.matches(".*[0-9]{3}.*")) {
            call(a, c.substring(5).replace("my ", "").trim());
            return true;
        }
        return false;
    }

    // "text mom hello from instagram"
    static final java.util.regex.Pattern MESSAGE = java.util.regex.Pattern.compile(
                "(text|message|send) (?:my )?(\\S+) (.+?)(?: (?:from|on|via|in) "
                + "(instagram|telegram|whatsapp|what's app|sms|messages))?");

    static void ask(MainActivity a, String c) {
        java.util.regex.Matcher m = MESSAGE.matcher(c);
        if (!m.matches()) { send(a, c); return; }
        String app = m.group(4);
        if (app == null) app = m.group(1).equals("message") ? "telegram" : "sms";
        waiting = c;
        until = android.os.SystemClock.elapsedRealtime() + 60000;
        a.awakeUntil = android.os.SystemClock.elapsedRealtime() + 20000;
        a.say("Send " + m.group(3) + " to " + m.group(2) + " on " + app + "? Say yes or no");
    }

    static void send(MainActivity a, String c) {
        java.util.regex.Matcher m = MESSAGE.matcher(c);
        if (!m.matches()) { a.say("Say text, a name, the message, then from which app"); return; }
        String who = m.group(2), text = m.group(3), app = m.group(4);
        if (app == null) app = m.group(1).equals("message") ? "telegram" : "sms";
        if (app.equals("telegram")) telegram(a, who, text);
        else if (app.equals("instagram"))
            a.open(share(text).setPackage("com.instagram.android"), "Instagram. Choose the chat");
        else if (app.startsWith("what")) {
            String number = number(a, who);
            if (number == null) return;
            String digits = number.replaceAll("[^0-9]", "");
            if (digits.length() == 9) digits = "998" + digits;
            a.open(new Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/" + digits + "?text="
                    + Uri.encode(text))).setPackage("com.whatsapp"), "WhatsApp");
        } else sms(a, who, text);
    }

    static Intent share(String text) {
        return new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
    }

    static void search(MainActivity a, String app, String text) {
        String name = app.replace(" ", ""), q = Uri.encode(text), url = null;
        if (name.equals("youtube")) url = "https://www.youtube.com/results?search_query=" + q;
        else if (name.equals("google") || name.equals("chrome")) url = "https://www.google.com/search?q=" + q;
        else if (name.equals("playstore")) url = "market://search?q=" + q;
        else if (name.equals("maps")) url = "geo:0,0?q=" + q;
        if (url != null) {
            a.open(new Intent(Intent.ACTION_VIEW, Uri.parse(url)), app);
            return;
        }
        Intent found = Apps.find(a, app);
        if (found == null) {
            a.say("I cannot find " + app);
            return;
        }
        Intent s = new Intent(Intent.ACTION_SEARCH)
                .setPackage(found.getComponent().getPackageName())
                .putExtra("query", text);
        if (s.resolveActivity(a.getPackageManager()) != null) a.open(s, app);
        else a.open(found, app + ". Search there yourself");
    }

    static void call(MainActivity a, String who) {
        String number = number(a, who);
        if (number != null) a.open(new Intent(Intent.ACTION_DIAL,
                Uri.parse("tel:" + Uri.encode(number))), "dialer");
    }

    static void sms(MainActivity a, String who, String text) {
        String number = number(a, who);
        if (number != null) a.open(new Intent(Intent.ACTION_SENDTO,
                Uri.parse("smsto:" + Uri.encode(number))).putExtra("sms_body", text), "messages");
    }

    static String number(MainActivity a, String who) {
        if (a.checkSelfPermission(Manifest.permission.READ_CONTACTS) != 0) {
            a.say("Please allow contacts");
            return null;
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
        return number;
    }

    static void telegram(MainActivity a, String who, String text) {
        String user = alias(TELEGRAM, who), target;
        if (!user.isEmpty()) {
            target = "domain=" + user;
        } else {
            String number = number(a, who);
            if (number == null) return;
            String digits = number.replaceAll("[^0-9]", "");
            if (digits.length() == 9) digits = "998" + digits;
            target = "phone=" + digits;
        }
        Intent i = new Intent(Intent.ACTION_VIEW,
                Uri.parse("tg://resolve?" + target + "&text=" + Uri.encode(text)));
        a.open(i.setPackage("org.telegram.messenger"), "Telegram");
    }
}
