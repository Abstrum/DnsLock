package com.dos.dnslock;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;

public class GuardService extends Service {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable restore = () -> Guard.enforce(this);
    private final Runnable poll = new Runnable() {
        public void run() { Guard.enforce(GuardService.this); handler.postDelayed(this, 10000); }
    };
    private final ContentObserver observer = new ContentObserver(handler) {
        public void onChange(boolean self, Uri uri) {
            handler.removeCallbacks(restore);
            handler.postDelayed(restore, 1000);
        }
    };

    @Override public void onCreate() {
        super.onCreate();
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("guard", "DNS guard", NotificationManager.IMPORTANCE_MIN));
        Notification n = new Notification.Builder(this, "guard")
                .setSmallIcon(android.R.drawable.ic_lock_lock)
                .setContentTitle("Private DNS is locked")
                .setContentIntent(PendingIntent.getActivity(this, 0,
                        new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE))
                .build();
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(1, n);
        for (String key : new String[]{Guard.MODE, Guard.HOST})
            getContentResolver().registerContentObserver(Settings.Global.getUriFor(key), false, observer);
        handler.post(poll);
    }

    @Override public int onStartCommand(Intent i, int flags, int id) { Guard.enforce(this); return START_STICKY; }

    @Override public void onDestroy() {
        getContentResolver().unregisterContentObserver(observer);
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent i) { return null; }
}
