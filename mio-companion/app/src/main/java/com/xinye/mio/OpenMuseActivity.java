package com.xinye.mio;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;

/** Tap target: open the Muse app if installed, else muse.ai in the browser. */
public class OpenMuseActivity extends Activity {
    private static final String[] MUSE_PACKAGES = {
            "com.facebook.aura",   // Muse from Meta (Google Play listing)
            "com.facebook.hatch"   // alternate package seen in some listings
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        MioAnimService.tryStart(this);
        boolean opened = false;
        for (String pkg : MUSE_PACKAGES) {
            Intent launch = getPackageManager().getLaunchIntentForPackage(pkg);
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(launch);
                opened = true;
                break;
            }
        }
        if (!opened) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://muse.ai"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (Exception ignored) {
                startActivity(new Intent(this, MainActivity.class));
            }
        }
        finish();
    }
}
