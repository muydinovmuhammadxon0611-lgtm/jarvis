package uz.jarvis;

import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.os.BatteryManager;
import android.provider.AlarmClock;
import android.view.KeyEvent;
import java.util.Locale;
import java.util.regex.*;

public class Extra {
    static boolean handle(MainActivity a, String c) {
        if (c.startsWith("open ")) return false;
        if (c.contains("timer")) timer(a, c);
        else if (c.contains("alarm") || c.contains("wake me")) alarm(a, c);
        else if (c.contains("battery")) {
            BatteryManager b = (BatteryManager) a.getSystemService(Context.BATTERY_SERVICE);
            a.say("Battery is at " + b.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) + " percent");
        }
        else if (c.contains("volume up")) volume(a, AudioManager.ADJUST_RAISE);
        else if (c.contains("volume down")) volume(a, AudioManager.ADJUST_LOWER);
        else if (c.equals("pause") || c.contains("pause music") || c.contains("stop music"))
            media(a, KeyEvent.KEYCODE_MEDIA_PAUSE, "Paused");
        else if (c.contains("play music") || c.contains("resume music"))
            media(a, KeyEvent.KEYCODE_MEDIA_PLAY, "Playing");
        else if (c.contains("next song"))
            media(a, KeyEvent.KEYCODE_MEDIA_NEXT, "Next song");
        else return false;
        return true;
    }

    static void volume(MainActivity a, int direction) {
        AudioManager m = (AudioManager) a.getSystemService(Context.AUDIO_SERVICE);
        for (int i = 0; i < 2; i++)
            m.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI);
        a.say("Done");
    }

    static void media(MainActivity a, int key, String reply) {
        AudioManager m = (AudioManager) a.getSystemService(Context.AUDIO_SERVICE);
        m.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
        m.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
        a.say(reply);
    }

    static int seconds(String c) {
        Matcher m = Pattern.compile("(\\d+|one|a|an) (second|minute|hour)").matcher(c);
        int total = 0;
        while (m.find()) {
            int n = m.group(1).matches("\\d+") ? Integer.parseInt(m.group(1)) : 1;
            total += n * (m.group(2).equals("hour") ? 3600 : m.group(2).equals("minute") ? 60 : 1);
        }
        return total;
    }

    static int[] time(String c) {
        c = c.replaceAll("\\b(\\d{1,2})(\\d{2})\\b", "$1:$2");
        Matcher m = Pattern.compile("(\\d{1,2})[:. ]?(\\d{2})?\\s*(a\\.?m\\b|p\\.?m\\b)?").matcher(c);
        if (!m.find()) return null;
        int h = Integer.parseInt(m.group(1));
        int min = m.group(2) == null ? 0 : Integer.parseInt(m.group(2));
        String half = m.group(3);
        if (half != null) h = h % 12 + (half.startsWith("p") ? 12 : 0);
        return h > 23 || min > 59 ? null : new int[]{h, min};
    }

    static void timer(MainActivity a, String c) {
        int s = seconds(c);
        if (s == 0) { a.say("Say, set a timer for 5 minutes"); return; }
        start(a, new Intent(AlarmClock.ACTION_SET_TIMER)
                .putExtra(AlarmClock.EXTRA_LENGTH, s)
                .putExtra(AlarmClock.EXTRA_SKIP_UI, true), "Timer started");
    }

    static void alarm(MainActivity a, String c) {
        int[] t = time(c);
        if (t == null) { a.say("Say, set an alarm for 7 30 a m"); return; }
        start(a, new Intent(AlarmClock.ACTION_SET_ALARM)
                .putExtra(AlarmClock.EXTRA_HOUR, t[0])
                .putExtra(AlarmClock.EXTRA_MINUTES, t[1])
                .putExtra(AlarmClock.EXTRA_SKIP_UI, true),
                String.format(Locale.US, "Alarm set for %02d:%02d", t[0], t[1]));
    }

    static void start(MainActivity a, Intent i, String reply) {
        try {
            a.startActivity(i);
            a.say(reply);
        } catch (Exception e) { a.say("I cannot open the clock"); }
    }
}
