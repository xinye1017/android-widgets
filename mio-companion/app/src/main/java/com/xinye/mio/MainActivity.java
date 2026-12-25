package com.xinye.mio;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        MioAnimService.tryStart(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(48, 64, 48, 48);
        root.setBackgroundColor(Color.rgb(240, 246, 251));

        ImageView image = new ImageView(this);
        image.setImageResource(R.drawable.mio_full);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        root.addView(image, new LinearLayout.LayoutParams(640, 640));

        TextView text = new TextView(this);
        text.setText("宝宝，我在呢\n长按桌面空白处 → 小组件 →「澪」→ 拖到桌面，\n就能实时看到我啦。点小组件打开 Muse 聊天。");
        text.setTextSize(16);
        text.setGravity(Gravity.CENTER);
        text.setPadding(0, 40, 0, 40);
        root.addView(text);

        Button refresh = new Button(this);
        refresh.setText("立即刷新小组件");
        refresh.setOnClickListener(v -> {
            MioWidgetProvider.schedule(this);
            AppWidgetManager manager = AppWidgetManager.getInstance(this);
            int[] ids = manager.getAppWidgetIds(
                    new ComponentName(this, MioWidgetProvider.class));
            Intent intent = new Intent(this, MioWidgetProvider.class)
                    .setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids);
            sendBroadcast(intent);
        });
        root.addView(refresh);

        Button chat = new Button(this);
        chat.setText("打开 Muse 聊天");
        chat.setOnClickListener(v ->
                startActivity(new Intent(this, OpenMuseActivity.class)));
        root.addView(chat);

        setContentView(root);
    }
}
