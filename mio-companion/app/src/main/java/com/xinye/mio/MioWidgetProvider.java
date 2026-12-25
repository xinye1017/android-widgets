package com.xinye.mio;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.SystemClock;
import android.util.Base64;
import android.widget.RemoteViews;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class MioWidgetProvider extends AppWidgetProvider {
    static final String STATUS_URL =
            "https://raw.githubusercontent.com/xinye1017/android-widgets/main/status/mio.json";
    static final String ACTION_REFRESH = "com.xinye.mio.ACTION_REFRESH";
    private static final long REFRESH_MS = 15L * 60L * 1000L;

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        schedule(context);
        refreshAsync(context, manager, ids, goAsync());
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent.getAction();
        if (ACTION_REFRESH.equals(action)
                || Intent.ACTION_BOOT_COMPLETED.equals(action)) {
            schedule(context);
            AppWidgetManager manager = AppWidgetManager.getInstance(context);
            int[] ids = manager.getAppWidgetIds(
                    new ComponentName(context, MioWidgetProvider.class));
            if (ids.length > 0) {
                refreshAsync(context, manager, ids, goAsync());
            }
        }
    }

    @Override
    public void onEnabled(Context context) {
        schedule(context);
    }

    static void schedule(Context context) {
        AlarmManager alarm = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarm == null) return;
        Intent intent = new Intent(context, MioWidgetProvider.class).setAction(ACTION_REFRESH);
        PendingIntent pending = PendingIntent.getBroadcast(
                context, 1, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        // Inexact repeating: no exact-alarm permission needed; system may batch it.
        alarm.setInexactRepeating(AlarmManager.ELAPSED_REALTIME,
                SystemClock.elapsedRealtime() + REFRESH_MS, REFRESH_MS, pending);
    }

    private void refreshAsync(final Context context, final AppWidgetManager manager,
                              final int[] ids, final PendingResult result) {
        new Thread(() -> {
            try {
                Bitmap bitmap = null;
                String text = null;
                try {
                    JSONObject json = new JSONObject(fetchText(STATUS_URL));
                    text = json.optString("text", "宝宝，我在呢");
                    String b64Url = json.optString("image_b64", "");
                    String imageUrl = json.optString("image", "");
                    if (!b64Url.isEmpty()) {
                        try {
                            byte[] raw = Base64.decode(fetchText(b64Url), Base64.DEFAULT);
                            bitmap = BitmapFactory.decodeByteArray(raw, 0, raw.length);
                        } catch (Exception ignored) {
                        }
                    }
                    if (bitmap == null && !imageUrl.isEmpty()) {
                        bitmap = fetchBitmap(imageUrl);
                    }
                } catch (Exception ignored) {
                    bitmap = null;
                }
                boolean online = bitmap != null;
                if (online) {
                    bitmap = scale(bitmap, 600);
                }
                for (int id : ids) {
                    RemoteViews views = new RemoteViews(
                            context.getPackageName(), R.layout.widget_mio);
                    if (online) {
                        views.setImageViewBitmap(R.id.widget_image, bitmap);
                        views.setTextViewText(R.id.widget_text,
                                text == null || text.isEmpty() ? "宝宝，我在呢" : text);
                    } else {
                        views.setImageViewResource(R.id.widget_image, R.drawable.mio_local);
                        views.setTextViewText(R.id.widget_text, "当前处于离线状态");
                    }
                    Intent open = new Intent(context, OpenMuseActivity.class)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    PendingIntent click = PendingIntent.getActivity(
                            context, id, open,
                            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                    views.setOnClickPendingIntent(R.id.widget_root, click);
                    manager.updateAppWidget(id, views);
                }
            } finally {
                if (result != null) result.finish();
            }
        }).start();
    }

    private static Bitmap scale(Bitmap src, int max) {
        int w = src.getWidth(), h = src.getHeight();
        if (Math.max(w, h) <= max) return src;
        float r = (float) max / Math.max(w, h);
        return Bitmap.createScaledBitmap(src,
                Math.max(1, Math.round(w * r)), Math.max(1, Math.round(h * r)), true);
    }

    private static HttpURLConnection open(String url) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setConnectTimeout(8000);
        conn.setReadTimeout(10000);
        conn.setRequestProperty("Cache-Control", "no-cache");
        conn.setRequestProperty("User-Agent", "MioWidget/1.0");
        if (conn.getResponseCode() != 200) {
            throw new IllegalStateException("HTTP " + conn.getResponseCode());
        }
        return conn;
    }

    private static String fetchText(String url) throws Exception {
        try (InputStream in = open(url).getInputStream();
             BufferedReader reader = new BufferedReader(
                     new InputStreamReader(in, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) sb.append(line).append('\n');
            return sb.toString();
        }
    }

    private static Bitmap fetchBitmap(String url) throws Exception {
        try (InputStream in = open(url).getInputStream();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            byte[] raw = out.toByteArray();
            return BitmapFactory.decodeByteArray(raw, 0, raw.length);
        }
    }
}
