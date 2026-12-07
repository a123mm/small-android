package com.normalwang.hello;

import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;
import android.view.Gravity;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        TextView tv = new TextView(this);
        tv.setText("小安卓 · 大用途\n构建链跑通了 ✅");
        tv.setTextSize(22);
        tv.setGravity(Gravity.CENTER);
        setContentView(tv);
    }
}
