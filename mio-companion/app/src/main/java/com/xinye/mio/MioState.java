package com.xinye.mio;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Calendar;

/** State machine: idle / working / happy / sleepy / offline (+ any face name).
 *  Remote state comes from status/mio.json "state"; local time is the fallback. */
final class MioState {
    private static final String PREFS = "mio_state";

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static void save(Context c, String state, String text, boolean online) {
        prefs(c).edit()
                .putString("state", state)
                .putString("text", text)
                .putBoolean("online", online)
                .putLong("updated", System.currentTimeMillis())
                .apply();
    }

    static String state(Context c) {
        SharedPreferences p = prefs(c);
        if (!p.getBoolean("online", false)
                && p.getLong("updated", 0) > 0) {
            return "offline";
        }
        String s = p.getString("state", "");
        if (s == null || s.isEmpty()) {
            int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
            return (hour >= 0 && hour < 6) ? "sleepy" : "idle";
        }
        return s;
    }

    static String text(Context c) {
        if ("offline".equals(state(c))) return "当前处于离线状态";
        String t = prefs(c).getString("text", "");
        return (t == null || t.isEmpty()) ? "宝宝，我在呢" : t;
    }

    /** Frame sequence per state; *_b frames are a 4% zoom "breathing" variant. */
    static int[] frames(String state) {
        switch (state) {
            case "working":
                return new int[]{R.drawable.full_working, R.drawable.full_working_b,
                        R.drawable.full_working, R.drawable.face_thinking,
                        R.drawable.face_thinking_b, R.drawable.full_working,
                        R.drawable.full_working_b};
            case "happy":
                return new int[]{R.drawable.full_happy, R.drawable.full_happy_b,
                        R.drawable.full_happy, R.drawable.face_laugh,
                        R.drawable.face_laugh_b, R.drawable.full_happy,
                        R.drawable.full_happy_b};
            case "sleepy":
                return new int[]{R.drawable.full_sleepy, R.drawable.full_sleepy_b,
                        R.drawable.full_sleepy, R.drawable.face_sleepy,
                        R.drawable.face_sleepy_b, R.drawable.full_sleepy,
                        R.drawable.full_sleepy_b};
            case "offline":
                return new int[]{R.drawable.face_troubled, R.drawable.face_troubled_b};
            case "shy":
                return new int[]{R.drawable.full_shy, R.drawable.full_shy_b,
                        R.drawable.full_shy, R.drawable.face_shy,
                        R.drawable.face_shy_b, R.drawable.full_shy,
                        R.drawable.full_shy_b};
            case "sad":
                return new int[]{R.drawable.face_sad, R.drawable.face_sad_b};
            case "angry":
                return new int[]{R.drawable.face_angry, R.drawable.face_angry_b};
            case "idle":
            default:
                // Full-body clay Mio is the main idle image, faces interleave.
                return new int[]{R.drawable.mio_full, R.drawable.mio_full_b,
                        R.drawable.mio_full, R.drawable.face_happy,
                        R.drawable.face_happy_b, R.drawable.mio_full,
                        R.drawable.mio_full_b, R.drawable.face_shy,
                        R.drawable.face_shy_b};
        }
    }

    static long tickMs(String state) {
        return "sleepy".equals(state) || "offline".equals(state) ? 1600L : 900L;
    }
}
