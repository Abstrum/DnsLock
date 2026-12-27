package com.dos.dnslock;

import android.Manifest;
import android.app.Activity;
import android.app.job.JobScheduler;
import android.content.Intent;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.text.InputType;
import android.widget.*;

public class MainActivity extends Activity {
    private TextView status;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setFitsSystemWindows(true);
        box.setPadding(48, 48, 48, 48);
        status = new TextView(this);
        status.setTextSize(16);
        EditText host = new EditText(this);
        host.setHint("DNS hostname, e.g. dns.adguard-dns.com");
        host.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        String saved = Guard.prefs(this).getString("host", "");
        if (saved.isEmpty()) saved = Settings.Global.getString(getContentResolver(), Guard.HOST);
        host.setText(saved);
        box.addView(status);
        box.addView(host);
        button(box, "Lock DNS", () -> {
            String h = host.getText().toString().trim();
            if (!Guard.permitted(this)) { toast("Run the ADB command first"); return; }
            if (!h.matches("[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")) { toast("Enter a valid hostname"); return; }
            Guard.prefs(this).edit().putString("host", h).putBoolean("on", true).commit();
            Guard.start(this);
            refresh();
        });
        button(box, "Unlock", () -> {
            Guard.prefs(this).edit().putBoolean("on", false).commit();
            getSystemService(JobScheduler.class).cancelAll();
            stopService(new Intent(this, GuardService.class));
            refresh();
        });
        button(box, "Allow unrestricted battery", () -> startActivity(new Intent(
                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName()))));
        setContentView(box);
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
    }

    private void button(LinearLayout box, String label, Runnable action) {
        Button btn = new Button(this);
        btn.setText(label);
        btn.setOnClickListener(v -> action.run());
        box.addView(btn);
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    private void refresh() {
        PowerManager pm = getSystemService(PowerManager.class);
        status.setText("Permission: " + (Guard.permitted(this) ? "granted" : "MISSING")
                + "\nBattery unrestricted: " + (pm.isIgnoringBatteryOptimizations(getPackageName()) ? "yes" : "no")
                + "\nLock: " + (Guard.enabled(this) ? "ON" : "off"));
    }

    @Override protected void onResume() { super.onResume(); Guard.start(this); refresh(); }
}
