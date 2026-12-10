package com.doubao.stackedrecents;

import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;

import java.lang.reflect.Method;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * 堆叠后台：把 Launcher3 QuickStep 的最近任务卡片做成层叠效果。
 *
 * 原理：GSI 上最近任务由 com.android.launcher3 的
 * com.android.quickstep.views.RecentsView 渲染（不是 SystemUI）。
 * 在它每帧 dispatchDraw 之前，给里面的 TaskView 子 View 统一施加
 * 缩放 + 上移 + Z 轴压叠，就能得到堆叠视觉。
 *
 * 只动 scale / translationY / translationZ，不动 translationX，
 * 所以左右翻页（PagedView 的滚动）依然正常工作。
 */
public class MainHook implements IXposedHookLoadPackage {

    private static final String LAUNCHER_PKG = "com.android.launcher3";
    private static final String RECENTS_CLASS = "com.android.quickstep.views.RecentsView";

    // ============ 可调参数 ============
    /** 每往后一张卡片缩小多少（0.045 = 4.5%） */
    private static final float SCALE_STEP = 0.045f;
    /** 最小缩放，防止太小的卡片看不清 */
    private static final float MIN_SCALE = 0.78f;
    /** 每往后一张卡片向上抬多少 dp（负数方向由代码处理） */
    private static final int LIFT_DP = 26;
    /** 最多堆叠多少张，超出的卡片恢复原始大小 */
    private static final int MAX_STACK = 8;
    // =================================

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (!LAUNCHER_PKG.equals(lpparam.packageName)) return;

        try {
            Class<?> cls = XposedHelpers.findClassIfExists(RECENTS_CLASS, lpparam.classLoader);
            if (cls == null) {
                log("未找到 " + RECENTS_CLASS + "，桌面版本可能不同");
                return;
            }
            if (hookDispatchDraw(cls)) {
                log("hook 成功 -> " + cls.getName());
            } else {
                log("未找到可挂的 dispatchDraw");
            }
        } catch (Throwable t) {
            log("hook 异常: " + t);
        }
    }

    /**
     * 沿继承链找第一个自己声明了 dispatchDraw(Canvas) 的类并挂上。
     * 只需要挂最近的一个，避免把 ViewGroup.dispatchDraw 也挂了导致全桌面受影响。
     */
    private boolean hookDispatchDraw(Class<?> cls) {
        Class<?> c = cls;
        while (c != null
                && !"android.view.View".equals(c.getName())
                && !"java.lang.Object".equals(c.getName())) {

            for (Method m : c.getDeclaredMethods()) {
                if (!"dispatchDraw".equals(m.getName())) continue;
                Class<?>[] ps = m.getParameterTypes();
                if (ps.length != 1 || ps[0] != Canvas.class) continue;

                XposedBridge.hookMethod(m, new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        try {
                            Object self = param.thisObject;
                            if (self instanceof ViewGroup) {
                                applyStack((ViewGroup) self);
                            }
                        } catch (Throwable ignored) {
                        }
                    }
                });
                log("挂在 " + c.getName() + ".dispatchDraw");
                return true;
            }
            c = c.getSuperclass();
        }
        return false;
    }

    private void applyStack(ViewGroup parent) {
        int n = parent.getChildCount();
        if (n <= 0) return;

        float density = parent.getResources().getDisplayMetrics().density;
        float lift = LIFT_DP * density;
        int shown = 0;

        for (int i = 0; i < n; i++) {
            View child = parent.getChildAt(i);
            if (child == null) continue;

            boolean isTaskView = child.getClass().getSimpleName().contains("TaskView");

            if (!isTaskView || shown >= MAX_STACK) {
                // 非卡片 / 超出堆叠上限：还原，避免残留变换
                if (isTaskView) {
                    child.setScaleX(1f);
                    child.setScaleY(1f);
                    child.setTranslationY(0f);
                    child.setTranslationZ(0f);
                }
                continue;
            }

            float scale = 1f - shown * SCALE_STEP;
            if (scale < MIN_SCALE) scale = MIN_SCALE;

            child.setPivotX(child.getWidth() / 2f);
            child.setPivotY(child.getHeight() / 2f);
            child.setScaleX(scale);
            child.setScaleY(scale);
            child.setTranslationY(-shown * lift);
            child.setTranslationZ(-shown);

            shown++;
        }
    }

    static void log(String msg) {
        try {
            XposedBridge.log("[StackedRecents] " + msg);
        } catch (Throwable ignored) {
        }
    }
}