package com.doubao.stackedrecents;

import android.app.Activity;
import android.os.Bundle;
import android.text.method.ScrollingMovementMethod;
import android.view.Gravity;
import android.widget.TextView;

public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        TextView tv = new TextView(this);
        tv.setText(
                "堆叠后台  v1.0\n\n"
              + "启用步骤：\n"
              + "1. 打开 LSPosed，勾选本模块\n"
              + "2. 作用域勾 com.android.launcher3\n"
              + "3. 强行停止桌面，或直接重启\n"
              + "4. 上滑进最近任务，卡片会层叠显示\n\n"
              + "调参（改源码后重新编译）：\n"
              + "MainHook.java 顶部四个常量\n"
              + "SCALE_STEP  每张缩小比例，默认 0.045\n"
              + "MIN_SCALE   最小缩放，默认 0.78\n"
              + "LIFT_DP     每张上移 dp，默认 26\n"
              + "MAX_STACK   最多堆叠张数，默认 8\n\n"
              + "日志过滤关键字：StackedRecents"
        );
        tv.setTextSize(15);
        tv.setGravity(Gravity.START);
        tv.setPadding(56, 140, 56, 56);
        tv.setMovementMethod(new ScrollingMovementMethod());

        setContentView(tv);
    }
}