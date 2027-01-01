package uz.jarvis;

import android.content.*;
import android.content.pm.*;
import java.util.Locale;

public class Apps {
    static Intent find(Context c, String name) {
        PackageManager pm = c.getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        String want = clean(name), found = null;
        if (want.isEmpty()) return null;
        for (ResolveInfo r : pm.queryIntentActivities(main, 0)) {
            String label = clean(r.loadLabel(pm).toString());
            if (label.equals(want)) { found = r.activityInfo.packageName; break; }
            if (found == null && label.contains(want)) found = r.activityInfo.packageName;
        }
        return found == null ? null : pm.getLaunchIntentForPackage(found);
    }

    static String clean(String s) {
        return s.toLowerCase(Locale.US).replace(" ", "");
    }
}
