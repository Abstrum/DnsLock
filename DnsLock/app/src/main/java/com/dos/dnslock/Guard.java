package com.dos.dnslock;

import android.Manifest;
import android.content.*;
import android.content.pm.PackageManager;
import android.provider.Settings;
import android.util.Log;

final class Guard {
    static final String MODE = "private_dns_mode", HOST = "private_dns_specifier";

    // Device-protected storage: readable after reboot, before first unlock
    static SharedPreferences prefs(Context c) {
        return c.createDeviceProtectedStorageContext().getSharedPreferences("guard", Context.MODE_PRIVATE);
    }

    static boolean enabled(Context c) { return prefs(c).getBoolean("on", false); }

    static boolean permitted(Context c) {
        return c.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED;
    }

    static void enforce(Context c) {
        String host = prefs(c).getString("host", "");
        if (!enabled(c) || host.isEmpty() || !permitted(c)) return;
        try {
            ContentResolver r = c.getContentResolver();
            if (!host.equals(Settings.Global.getString(r, HOST))) Settings.Global.putString(r, HOST, host);
            if (!"hostname".equals(Settings.Global.getString(r, MODE))) Settings.Global.putString(r, MODE, "hostname");
        } catch (Exception e) {
            Log.e("DnsLock", "restore failed", e);
        }
    }

    static void start(Context c) {
        if (!enabled(c)) return;
        enforce(c);
        WatchJob.schedule(c);
        try {
            c.startForegroundService(new Intent(c, GuardService.class));
        } catch (Exception e) {
            Log.w("DnsLock", "service start blocked", e); // the jobs still cover us
        }
    }
}
