package com.smallandroid.finder;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 小安卓·搜索 —— 手机版 Everything：输入关键词，边扫边出结果。
 * 体积目标：< 20 KB。不建索引（省内存省电），走实时递归。
 */
public class MainActivity extends Activity {
    private static final String ROOT = Environment.getExternalStorageDirectory().getAbsolutePath();
    private static final int MAX_RESULTS = 300;

    private final List<String> results = new ArrayList<>();
    private ArrayAdapter<String> adapter;
    private TextView status;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final AtomicBoolean cancel = new AtomicBoolean(true);
    private Thread worker;
    private long scanned;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        final EditText input = new EditText(this);
        input.setHint("输入文件名关键词，边打边搜…");
        input.setSingleLine(true);
        root.addView(input, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        status = new TextView(this);
        status.setTextSize(12);
        status.setPadding(30, 10, 30, 10);
        root.addView(status);

        final ListView list = new ListView(this);
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, results);
        list.setAdapter(adapter);
        root.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        setContentView(root);

        // Android 11+ 全盘搜索需要「所有文件访问」权限
        if (Build.VERSION.SDK_INT >= 30 && !Environment.isExternalStorageManager()) {
            status.setText("需要「所有文件访问」权限 —— 点这里去授予");
            status.setOnClickListener(v -> {
                try {
                    startActivity(new Intent(
                            Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                            Uri.parse("package:" + getPackageName())));
                } catch (Exception e) {
                    try {
                        startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
                    } catch (Exception ignored) {
                    }
                }
            });
        } else {
            status.setText("输入关键词开始搜索");
        }

        input.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { }
            public void afterTextChanged(Editable e) { startSearch(e.toString().trim()); }
        });

        list.setOnItemClickListener((parent, view, pos, id) ->
                Toast.makeText(this, results.get(pos), Toast.LENGTH_LONG).show());

        // 允许从别处唤起并直接带关键词：adb shell am start -e q mp4 ...
        String preset = getIntent() == null ? null : getIntent().getStringExtra("q");
        if (preset != null && !preset.isEmpty()) {
            input.setText(preset);
            input.setSelection(preset.length());
        }
    }

    private void startSearch(final String query) {
        cancel.set(true);
        if (worker != null) worker.interrupt();
        results.clear();
        adapter.notifyDataSetChanged();

        if (query.isEmpty()) {
            status.setText("输入关键词开始搜索");
            return;
        }

        final AtomicBoolean stop = new AtomicBoolean(false);
        cancel.set(false);
        scanned = 0;
        status.setText("搜索中…");

        worker = new Thread(() -> {
            walk(new File(ROOT), query.toLowerCase(), stop);
            ui.post(() -> {
                if (!stop.get()) {
                    status.setText("找到 " + results.size() + " 项 · 扫了 " + scanned + " 个文件");
                }
            });
        }, "finder");
        worker.setDaemon(true);
        worker.start();
    }

    private void walk(File dir, String needle, AtomicBoolean stop) {
        if (stop.get() || cancel.get() || results.size() >= MAX_RESULTS) return;
        File[] kids = dir.listFiles();
        if (kids == null) return;
        for (File f : kids) {
            if (stop.get() || cancel.get() || results.size() >= MAX_RESULTS) return;
            scanned++;
            String lower = f.getName().toLowerCase();
            if (lower.contains(needle)) {
                final String path = f.getAbsolutePath();
                ui.post(() -> {
                    results.add(path);
                    adapter.notifyDataSetChanged();
                    status.setText("已找到 " + results.size() + " 项…");
                });
            }
            if (f.isDirectory() && !lower.equals("android") && !lower.startsWith(".")) {
                walk(f, needle, stop);
            }
        }
    }
}
