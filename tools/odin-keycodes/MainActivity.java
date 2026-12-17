package dev.fenger94.odinkeys;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayDeque;
import java.util.Locale;

public final class MainActivity extends Activity {
    private final ArrayDeque<String> events = new ArrayDeque<>();
    private TextView log;
    private ScrollView scroll;

    private TextView line(String text, int color) {
        TextView view = new TextView(this);
        view.setTypeface(Typeface.MONOSPACE);
        view.setTextSize(16);
        view.setTextColor(color);
        view.setText(text);
        return view;
    }

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        int pad = Math.round(16 * getResources().getDisplayMetrics().density);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xff101820);
        root.setPadding(pad, 0, pad, pad);
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.addView(line("依次按右、下、上、左四个实体键", 0xfff0f6fa),
                new LinearLayout.LayoutParams(0, -2, 1));
        Button clear = new Button(this);
        clear.setText("清空");
        clear.setOnClickListener(v -> {
            events.clear();
            log.setText("");
        });
        bar.addView(clear);
        root.addView(bar);
        root.addView(line("Event   keyCode  scanCode  Android key", 0xff5fe1cd));
        log = line("", 0xfff0f6fa);
        scroll = new ScrollView(this);
        scroll.addView(log);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        int code = e.getKeyCode();
        if (!KeyEvent.isGamepadButton(code) && !e.isFromSource(InputDevice.SOURCE_GAMEPAD)
                && !e.isFromSource(InputDevice.SOURCE_JOYSTICK) && !e.isFromSource(InputDevice.SOURCE_DPAD)) {
            return super.dispatchKeyEvent(e);
        }
        if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() > 0) return true;
        if (e.getAction() != KeyEvent.ACTION_DOWN && e.getAction() != KeyEvent.ACTION_UP) {
            return super.dispatchKeyEvent(e);
        }
        if (events.size() == 32) events.removeFirst();
        events.addLast(String.format(Locale.ROOT, "%-6s %8d %9d  %s",
                e.getAction() == KeyEvent.ACTION_DOWN ? "DOWN" : "UP",
                code, e.getScanCode(), KeyEvent.keyCodeToString(code)));
        log.setText(String.join("\n", events));
        scroll.post(() -> scroll.fullScroll(ScrollView.FOCUS_DOWN));
        return true;
    }
}
