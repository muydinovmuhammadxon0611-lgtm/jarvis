package uz.jarvis;

import android.app.AlertDialog;
import android.content.*;
import android.widget.*;

public class Prefs {
    static final String[] COLORS = {"Orange", "Blue", "Green", "Purple"};
    static final int[][] SHADES = {{0xFFFFC27A, 0xFFD9482B}, {0xFF7AD0FF, 0xFF2B5FD9},
            {0xFF9BF0A8, 0xFF178F5A}, {0xFFD6A8FF, 0xFF6B2BD9}};
    static final String[] SIZES = {"Small", "Medium", "Large"};
    static final int[] DP = {56, 68, 84};

    static SharedPreferences get(Context c) {
        return c.getSharedPreferences("jarvis", Context.MODE_PRIVATE);
    }

    static EditText field(LinearLayout box, String label, String value) {
        TextView t = new TextView(box.getContext());
        t.setText(label);
        box.addView(t);
        EditText e = new EditText(box.getContext());
        e.setText(value);
        box.addView(e);
        return e;
    }

    static Spinner list(LinearLayout box, String label, String[] items, int selected) {
        TextView t = new TextView(box.getContext());
        t.setText(label);
        box.addView(t);
        Spinner s = new Spinner(box.getContext());
        s.setAdapter(new ArrayAdapter<>(box.getContext(),
                android.R.layout.simple_spinner_dropdown_item, items));
        s.setSelection(selected);
        box.addView(s);
        return s;
    }

    static void open(MainActivity a) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(48, 24, 48, 24);
        EditText name = field(box, "Your name", get(a).getString("name", "boss"));
        Spinner color = list(box, "Button color", COLORS, get(a).getInt("color", 0));
        Spinner size = list(box, "Button size", SIZES, get(a).getInt("size", 1));
        EditText commands = field(box, "My commands, one per line:\nwork mode = open telegram; volume up",
                get(a).getString("commands", ""));
        commands.setMinLines(3);
        ScrollView scroll = new ScrollView(a);
        scroll.addView(box);
        new AlertDialog.Builder(a).setTitle("Jarvis settings").setView(scroll)
                .setPositiveButton("Save", (d, w) -> {
                    get(a).edit().putString("name", name.getText().toString().trim())
                            .putInt("color", color.getSelectedItemPosition())
                            .putInt("size", size.getSelectedItemPosition())
                            .putString("commands", commands.getText().toString()).apply();
                    a.say("Saved");
                })
                .setNeutralButton("API key", (d, w) -> Brain.askKey(a))
                .setNegativeButton("Cancel", null).show();
    }
}
