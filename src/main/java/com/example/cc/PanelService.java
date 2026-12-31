package com.example.cc;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.os.IBinder;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public class PanelService extends Service {
    private WindowManager wm;
    private View handle, panel;
    private boolean torchOn;
    private String torchId;
    private CameraManager camera;

    private final CameraManager.TorchCallback torchCallback = new CameraManager.TorchCallback() {
        @Override
        public void onTorchModeChanged(String id, boolean on) {
            if (id.equals(torchId)) torchOn = on;
        }
    };

    @Override
    public IBinder onBind(Intent i) { return null; }

    @Override
    public void onCreate() {
        super.onCreate();
        NotificationChannel ch = new NotificationChannel("cc", "Control Center",
                NotificationManager.IMPORTANCE_MIN);
        getSystemService(NotificationManager.class).createNotificationChannel(ch);
        startForeground(1, new Notification.Builder(this, "cc")
                .setContentTitle("Control Center চালু আছে")
                .setSmallIcon(android.R.drawable.ic_menu_manage)
                .build());

        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        camera = (CameraManager) getSystemService(CAMERA_SERVICE);
        try {
            for (String id : camera.getCameraIdList()) {
                Boolean flash = camera.getCameraCharacteristics(id)
                        .get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                if (flash != null && flash) { torchId = id; break; }
            }
        } catch (Exception ignored) { }
        camera.registerTorchCallback(torchCallback, null);

        if (!Settings.canDrawOverlays(this)) { stopSelf(); return; }

        handle = new View(this);
        handle.setBackground(round(0xAAFFFFFF, 20));
        handle.setOnClickListener(v -> open());
        WindowManager.LayoutParams p = params(36, 220);
        p.gravity = Gravity.END | Gravity.TOP;
        p.y = 250;
        wm.addView(handle, p);
    }

    private WindowManager.LayoutParams params(int w, int h) {
        return new WindowManager.LayoutParams(w, h,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    private void open() {
        if (panel != null) return;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(40, 40, 40, 40);
        box.setBackground(round(0xEE202124, 60));

        button(box, "টর্চ", () -> {
            try {
                if (torchId != null) camera.setTorchMode(torchId, !torchOn);
            } catch (Exception e) { toast("টর্চ চালু করা গেল না"); }
        });
        button(box, "Wi-Fi", () -> go(android.os.Build.VERSION.SDK_INT >= 29
                ? Settings.Panel.ACTION_WIFI : Settings.ACTION_WIFI_SETTINGS));
        button(box, "Bluetooth", () -> go(Settings.ACTION_BLUETOOTH_SETTINGS));

        int id = getResources().getIdentifier(
                "config_screenBrightnessSettingMaximum", "integer", "android");
        int max = id != 0 ? getResources().getInteger(id) : 255;
        int now = Settings.System.getInt(getContentResolver(),
                Settings.System.SCREEN_BRIGHTNESS, max / 2);
        slider(box, "ব্রাইটনেস", max, now, value -> {
            if (!Settings.System.canWrite(this)) { toast("Brightness অনুমতি দিন"); return; }
            Settings.System.putInt(getContentResolver(),
                    Settings.System.SCREEN_BRIGHTNESS_MODE, 0);
            Settings.System.putInt(getContentResolver(),
                    Settings.System.SCREEN_BRIGHTNESS, Math.max(1, value));
        });

        AudioManager audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        slider(box, "ভলিউম", audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC),
                audio.getStreamVolume(AudioManager.STREAM_MUSIC),
                value -> audio.setStreamVolume(AudioManager.STREAM_MUSIC, value, 0));

        button(box, "✕ বন্ধ", this::close);

        panel = box;
        WindowManager.LayoutParams p = params(700, WindowManager.LayoutParams.WRAP_CONTENT);
        p.gravity = Gravity.CENTER;
        wm.addView(panel, p);
    }

    private void button(LinearLayout box, String text, Runnable action) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(Color.WHITE);
        b.setBackground(round(0xFF3C4043, 40));
        b.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 10, 0, 10);
        box.addView(b, lp);
    }

    private interface Change { void set(int value); }

    private void slider(LinearLayout box, String label, int max, int now, Change change) {
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextColor(Color.WHITE);
        box.addView(t);
        SeekBar s = new SeekBar(this);
        s.setMax(max);
        s.setProgress(now);
        s.setPadding(30, 30, 30, 30);
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar bar, int v, boolean user) {
                if (user) change.set(v);
            }
            public void onStartTrackingTouch(SeekBar bar) { }
            public void onStopTrackingTouch(SeekBar bar) { }
        });
        box.addView(s);
    }

    private void go(String action) {
        close();
        startActivity(new Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    private void close() {
        if (panel != null) { wm.removeView(panel); panel = null; }
    }

    @Override
    public void onDestroy() {
        close();
        if (handle != null) wm.removeView(handle);
        camera.unregisterTorchCallback(torchCallback);
        super.onDestroy();
    }
}
