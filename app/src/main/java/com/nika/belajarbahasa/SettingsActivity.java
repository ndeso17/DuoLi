package com.nika.belajarbahasa;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Minimal toggle UI. No XML layout; built in code to keep the module small. */
public class SettingsActivity extends Activity {

    static final String PREFS = "bb_hook";
    static final String KEY_ENABLED = "enabled";
    static final String KEY_HEARTS  = "unlimited_hearts";
    static final String KEY_PREMIUM = "premium";
    static final String KEY_NOADS   = "no_ads";
    static final String KEY_CAP     = "energy_cap";

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        SharedPreferences sp = getSharedPreferences(PREFS, MODE_WORLD_READABLE);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 64, 48, 48);

        TextView title = new TextView(this);
        title.setText("BelajarBahasa Hook");
        title.setTextSize(22);
        title.setGravity(Gravity.START);
        root.addView(title);

        TextView status = new TextView(this);
        status.setText("Target: com.duolingo\nToggles apply after Duolingo restart.");
        status.setPadding(0, 12, 0, 24);
        root.addView(status);

        final CheckBox cbEnabled = check(sp, KEY_ENABLED, "Module enabled", root);
        final CheckBox cbHearts  = check(sp, KEY_HEARTS,  "Unlimited hearts / energy", root);
        final CheckBox cbPremium = check(sp, KEY_PREMIUM, "Premium (super) unlocked", root);
        final CheckBox cbNoAds   = check(sp, KEY_NOADS,   "Remove ads", root);

        TextView capLabel = new TextView(this);
        capLabel.setText("Energy cap:");
        capLabel.setPadding(0, 24, 0, 4);
        root.addView(capLabel);

        final EditText capInput = new EditText(this);
        capInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        capInput.setText(String.valueOf(sp.getInt(KEY_CAP, 9999)));
        root.addView(capInput);

        Button save = new Button(this);
        save.setText("Save");
        save.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                int cap;
                try { cap = Integer.parseInt(capInput.getText().toString().trim()); }
                catch (Exception e) { cap = 9999; }
                getSharedPreferences(PREFS, MODE_WORLD_READABLE).edit()
                        .putBoolean(KEY_ENABLED, cbEnabled.isChecked())
                        .putBoolean(KEY_HEARTS, cbHearts.isChecked())
                        .putBoolean(KEY_PREMIUM, cbPremium.isChecked())
                        .putBoolean(KEY_NOADS, cbNoAds.isChecked())
                        .putInt(KEY_CAP, cap)
                        .apply();
                capInput.clearFocus();
                status.setText("Saved. Restart Duolingo to apply.");
            }
        });
        root.addView(save);

        setContentView(root);
    }

    private CheckBox check(SharedPreferences sp, String key, String label, LinearLayout root) {
        CheckBox cb = new CheckBox(this);
        cb.setText(label);
        cb.setChecked(sp.getBoolean(key, true));
        root.addView(cb);
        return cb;
    }
}
