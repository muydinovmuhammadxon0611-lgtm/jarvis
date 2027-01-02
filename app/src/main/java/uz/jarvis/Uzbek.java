package uz.jarvis;

public class Uzbek {
    static String command(String s) {
        String c = s.replaceAll("[‘’ʻʼ`]", "'").replaceAll("[.,?!]", "").trim();
        if (c.startsWith("salom") || c.startsWith("assalomu")) return "hello";
        if (c.matches(".*soat (nechi|necha).*")) return "time";
        if (c.contains("fonar") || c.contains("chiroq"))
            return c.contains("o'chir") ? "flashlight off" : "flashlight on";
        if (c.contains("kamera")) return "camera";
        if (c.matches(".+(ga|ka|qa) (qo'ng'iroq|telefon) qil.*"))
            return "call " + person(c.replaceAll("(ga|ka|qa) (qo'ng'iroq|telefon) qil.*", ""));
        c = c.replaceFirst("^telegram(dan|da) ", "");
        if (c.matches("\\S+(ga|ka|qa) sms .+ (yoz|yubor)"))
            return c.replaceAll("^(\\S+?)(ga|ka|qa) sms (.+?)( deb)? (yoz|yubor)$", "text $1 $3")
                    .replaceFirst("text (\\S+)", "text " + person(c.replaceAll("(ga|ka|qa) sms .*", "")));
        if (c.matches("\\S+(ga|ka|qa) .+ (yoz|yubor)"))
            return "message " + person(c.replaceAll("^(\\S+?)(ga|ka|qa) .*", "$1")) + " "
                    + c.replaceAll("^\\S+?(ga|ka|qa) (.+?)( deb)? (yoz|yubor)$", "$2");
        if (c.matches(".+?'?dan .+ (qidir|top)"))
            return c.replaceAll("^(.+?)'?dan (.+) (qidir|top)$", "search $1 for $2");
        if (c.matches(".+ och"))
            return "open " + c.replaceAll("('?ni)? och$", "");
        return c;
    }

    static String person(String name) {
        switch (name.trim()) {
            case "oyim": case "onam": return "mom";
            case "dadam": case "adam": case "otam": return "dad";
            case "buvim": return "grandma";
            case "bobom": return "grandad";
            default: return name.trim();
        }
    }

    static String reply(String t) {
        switch (t) {
            case "Jarvis is ready": return "Jarvis tayyor";
            case "Yes, boss": return "Eshitaman";
            case "Hello, boss. How can I help?": return "Salom! Nima xizmat?";
            case "Flashlight on": return "Fonar yondi";
            case "Flashlight off": return "Fonar o'chdi";
            case "Flashlight failed": return "Fonar ishlamadi";
            case "Please allow contacts": return "Kontaktlarga ruxsat bering";
            case "Hold the screen and add your API key": return "Ekranni bosib turib, kalitni kiriting";
        }
        if (t.startsWith("It is ")) return "Hozir soat " + t.substring(6);
        if (t.startsWith("Opening ")) return t.substring(8) + " ochilmoqda";
        if (t.startsWith("I cannot find ")) return t.substring(14) + " topilmadi";
        if (t.startsWith("I cannot open ")) return t.substring(14) + " ochilmadi";
        return t;
    }
}
