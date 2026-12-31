package com.example.cc;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(48, 160, 48, 48);
        add(box, "১. Overlay অনুমতি দিন", () -> ask(Settings.ACTION_MANAGE_OVERLAY_PERMISSION));
        add(box, "২. Brightness অনুমতি দিন", () -> ask(Settings.ACTION_MANAGE_WRITE_SETTINGS));
        add(box, "৩. চালু করুন", () -> {
            if (Settings.canDrawOverlays(this)) {
                startForegroundService(new Intent(this, PanelService.class));
            } else {
                Toast.makeText(this, "আগে Overlay অনুমতি দিন", Toast.LENGTH_SHORT).show();
            }
        });
        add(box, "বন্ধ করুন", () -> stopService(new Intent(this, PanelService.class)));
        setContentView(box);
    }

    private void add(LinearLayout box, String text, Runnable action) {
        Button button = new Button(this);
        button.setText(text);
        button.setOnClickListener(v -> action.run());
        box.addView(button);
    }

    private void ask(String action) {
        startActivity(new Intent(action, Uri.parse("package:" + getPackageName())));
    }
}
