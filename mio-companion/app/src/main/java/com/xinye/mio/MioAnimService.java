package com.xinye.mio;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.appwidget.AppWidgetManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.widget.RemoteViews;

/**
 * Drives widget frame animation. RemoteViews cannot play GIFs, so we rotate
 * drawable frames with partiallyUpdateAppWidget (same layout, only the image
 * resource changes). Pauses when the screen is off to save battery.
 * Started only from user interaction (app open / widget tap) per Android 14
 * FGS rules; if start is refused the widget simply stays on a static frame.
 */
public class MioAnimService extends Service {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int frameIndex = 0;
    private String lastState = "";
    private BroadcastReceiver screenReceiver;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            if (pm != null && !pm.isInteractive()) {
                handler.postDelayed(this, 5000); // screen off: idle poll, no updates
                return;
            }
            String state = MioState.state(MioAnimService.this);
            if (!state.equals(lastState)) {
                lastState = state;
                frameIndex = 0;
                MioWidgetProvider.renderAll(MioAnimService.this, true);
            }
            int[] frames = MioState.frames(state);
            int res = frames[frameIndex % frames.length];
            frameIndex++;
            AppWidgetManager manager = AppWidgetManager.getInstance(MioAnimService.this);
            int[] ids = manager.getAppWidgetIds(
                    new ComponentName(MioAnimService.this, MioWidgetProvider.class));
            if (ids.length == 0) {
                stopSelf();
                return;
            }
            for (int id : ids) {
                RemoteViews views = new RemoteViews(getPackageName(), R.layout.widget_mio);
                views.setImageViewResource(R.id.widget_image, res);
                try {
                    manager.partiallyUpdateAppWidget(id, views);
                } catch (Exception e) {
                    MioWidgetProvider.renderAll(MioAnimService.this, false);
                    break;
                }
            }
            handler.postDelayed(this, MioState.tickMs(state));
        }
    };

    static void tryStart(Context context) {
        try {
            Intent intent = new Intent(context, MioAnimService.class);
            if (Build.VERSION.SDK_INT >= 26) {
                context.startForegroundService(intent);
            } else {
                context.startService(intent);
            }
        } catch (Exception ignored) {
            // Background FGS start refused: static frame fallback.
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26 && nm != null) {
            nm.createNotificationChannel(new NotificationChannel(
                    "mio_anim", "澪小组件动画", NotificationManager.IMPORTANCE_MIN));
        }
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent pending = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, "mio_anim")
                : new Notification.Builder(this);
        Notification notification = builder
                .setContentTitle("澪在桌面陪你")
                .setContentText("小组件动画运行中，熄屏自动暂停")
                .setSmallIcon(R.drawable.face_happy)
                .setContentIntent(pending)
                .setOngoing(true)
                .build();
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(1, notification,
                        android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                startForeground(1, notification);
            }
        } catch (Exception e) {
            stopSelf();
            return;
        }
        screenReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (Intent.ACTION_SCREEN_ON.equals(intent.getAction())) {
                    handler.removeCallbacks(tick);
                    handler.post(tick);
                } else if (Intent.ACTION_SCREEN_OFF.equals(intent.getAction())) {
                    handler.removeCallbacks(tick);
                }
            }
        };
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_SCREEN_ON);
        filter.addAction(Intent.ACTION_SCREEN_OFF);
        registerReceiver(screenReceiver, filter);
        handler.post(tick);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(tick);
        if (screenReceiver != null) {
            try {
                unregisterReceiver(screenReceiver);
            } catch (Exception ignored) {
            }
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
