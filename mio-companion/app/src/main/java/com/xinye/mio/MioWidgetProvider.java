package com.xinye.mio;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.widget.RemoteViews;

import org.json.JSONObject;

import java.io.BufferedReader;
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
        renderAll(context, false);
        refreshAsync(context, goAsync());
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent.getAction();
        if (ACTION_REFRESH.equals(action)
                || Intent.ACTION_BOOT_COMPLETED.equals(action)) {
            schedule(context);
            refreshAsync(context, goAsync());
        }
    }

    @Override
    public void onEnabled(Context context) {
        schedule(context);
        renderAll(context, false);
    }

    static void schedule(Context context) {
        AlarmManager alarm = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarm == null) return;
        Intent intent = new Intent(context, MioWidgetProvider.class).setAction(ACTION_REFRESH);
        PendingIntent pending = PendingIntent.getBroadcast(
                context, 1, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        alarm.setInexactRepeating(AlarmManager.ELAPSED_REALTIME,
                SystemClock.elapsedRealtime() + REFRESH_MS, REFRESH_MS, pending);
    }

    /** Full render: current state's first frame + status text + click target. */
    static void renderAll(Context context, boolean partial) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(
                new ComponentName(context, MioWidgetProvider.class));
        String state = MioState.state(context);
        int frame = MioState.frames(state)[0];
        for (int id : ids) {
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_mio);
            views.setImageViewResource(R.id.widget_image, frame);
            views.setTextViewText(R.id.widget_text, MioState.text(context));
            Intent open = new Intent(context, OpenMuseActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            PendingIntent click = PendingIntent.getActivity(
                    context, id, open,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            views.setOnClickPendingIntent(R.id.widget_root, click);
            if (partial) {
                manager.partiallyUpdateAppWidget(id, views);
            } else {
                manager.updateAppWidget(id, views);
            }
        }
    }

    private void refreshAsync(final Context context, final PendingResult result) {
        new Thread(() -> {
            try {
                try {
                    JSONObject json = new JSONObject(fetchText(STATUS_URL));
                    String state = json.optString("state", "");
                    String text = json.optString("text", "宝宝，我在呢");
                    MioState.save(context, state, text, true);
                } catch (Exception e) {
                    MioState.save(context,
                            MioState.prefs(context).getString("state", ""),
                            MioState.prefs(context).getString("text", ""), false);
                }
                renderAll(context, false);
            } finally {
                if (result != null) result.finish();
            }
        }).start();
    }

    private static String fetchText(String url) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setConnectTimeout(8000);
        conn.setReadTimeout(10000);
        conn.setRequestProperty("Cache-Control", "no-cache");
        conn.setRequestProperty("User-Agent", "MioWidget/2.0");
        if (conn.getResponseCode() != 200) {
            throw new IllegalStateException("HTTP " + conn.getResponseCode());
        }
        try (InputStream in = conn.getInputStream();
             BufferedReader reader = new BufferedReader(
                     new InputStreamReader(in, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) sb.append(line).append('\n');
            return sb.toString();
        }
    }
}
