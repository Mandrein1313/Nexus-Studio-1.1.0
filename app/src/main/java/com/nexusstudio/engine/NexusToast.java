package com.nexusstudio.engine;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.snackbar.Snackbar;

public final class NexusToast {

    public enum Type {
        INFORMATION(
                "Information",
                "i",
                "#0F294A", // พื้นหลังเข้ม
                "#2563EB", // แถบซ้าย / badge
                "#1D4ED8"  // ขอบบาง
        ),
        SUCCESS(
                "Success",
                "✓",
                "#0B331C",
                "#16A34A",
                "#15803D"
        ),
        CAUTION(
                "Caution",
                "!",
                "#3B2D05",
                "#EAB308",
                "#CA8A04"
        ),
        WARNING(
                "Warning",
                "▲",
                "#431A05",
                "#EA580C",
                "#C2410C"
        ),
        DANGER(
                "Danger",
                "!",
                "#450A0A",
                "#DC2626",
                "#B91C1C"
        ),
        CRITICAL(
                "Critical",
                "!",
                "#340B4A",
                "#9333EA",
                "#7E22CE"
        );

        public final String defaultHeading;
        public final String symbol;
        public final String bgColor;
        public final String accentColor;
        public final String borderColor;

        Type(String defaultHeading, String symbol, String bgColor, String accentColor, String borderColor) {
            this.defaultHeading = defaultHeading;
            this.symbol = symbol;
            this.bgColor = bgColor;
            this.accentColor = accentColor;
            this.borderColor = borderColor;
        }
    }

    private NexusToast() {}

    /**
     * เลือกประเภทสีของ Toast อัตโนมัติตามข้อความ
     */
    public static void showSmart(Context context, String message) {
        if (message == null || message.trim().isEmpty()) return;
        String m = message.toLowerCase();
        if (m.contains("ไม่สำเร็จ") || m.contains("ผิดพลาด") || m.contains("error") || m.contains("fail") || m.contains("❌") || m.contains("ลบไม่")) {
            danger(context, message);
        } else if (m.contains("ยังไม่ได้") || m.contains("กรุณา") || m.contains("ไม่ถูกต้อง") || m.contains("เตือน") || m.contains("warning") || m.contains("⚠")) {
            warning(context, message);
        } else if (m.contains("สำเร็จ") || m.contains("เรียบร้อย") || m.contains("บันทึก") || m.contains("คัดลอก") || m.contains("✅") || m.contains("saved")) {
            success(context, message);
        } else if (m.contains("มีอยู่แล้ว") || m.contains("ยังไม่พร้อม") || m.contains("caution")) {
            caution(context, message);
        } else if (m.contains("critical") || m.contains("ไม่สามารถจัดเก็บ")) {
            critical(context, message);
        } else {
            info(context, message);
        }
    }


    public static void info(Context context, String message) {
        show(context, Type.INFORMATION, null, message, null, Toast.LENGTH_SHORT);
    }

    public static void success(Context context, String message) {
        show(context, Type.SUCCESS, null, message, null, Toast.LENGTH_SHORT);
    }

    public static void caution(Context context, String message) {
        show(context, Type.CAUTION, null, message, null, Toast.LENGTH_LONG);
    }

    public static void warning(Context context, String message) {
        show(context, Type.WARNING, null, message, null, Toast.LENGTH_LONG);
    }

    public static void danger(Context context, String message) {
        show(context, Type.DANGER, null, message, null, Toast.LENGTH_LONG);
    }

    public static void critical(Context context, String message) {
        show(context, Type.CRITICAL, null, message, null, Toast.LENGTH_LONG);
    }

    public static void show(
            @NonNull Context context,
            @NonNull Type type,
            @Nullable String heading,
            @NonNull String message,
            @Nullable String actionLabel,
            int duration
    ) {
        Runnable task = () -> {
            Context appContext = context.getApplicationContext();
            View customView = buildView(appContext, type, heading, message, actionLabel, false);

            Toast toast = new Toast(appContext);
            toast.setDuration(duration);
            toast.setGravity(Gravity.BOTTOM | Gravity.FILL_HORIZONTAL, 0, dp(appContext, 24));
            toast.setView(customView);
            toast.show();
        };

        if (Looper.myLooper() == Looper.getMainLooper()) {
            task.run();
        } else {
            new Handler(Looper.getMainLooper()).post(task);
        }
    }

    /**
     * ใช้เมื่อต้องการให้ปุ่ม Action กดได้จริงบนหน้าจอ Activity
     */
    public static void showWithAction(
            @NonNull Activity activity,
            @NonNull Type type,
            @Nullable String heading,
            @NonNull String message,
            @NonNull String actionLabel,
            @Nullable View.OnClickListener onActionClick
    ) {
        View anchor = activity.findViewById(android.R.id.content);
        if (anchor == null) {
            show(activity, type, heading, message, actionLabel, Toast.LENGTH_LONG);
            return;
        }

        String title = (heading == null || heading.trim().isEmpty()) ? type.defaultHeading : heading.trim();
        Snackbar snackbar = Snackbar.make(anchor, title + "  " + message, Snackbar.LENGTH_LONG);

        View snackView = snackbar.getView();
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor(type.bgColor));
        bg.setCornerRadius(dp(activity, 8));
        bg.setStroke(dp(activity, 1), Color.parseColor(type.borderColor));
        snackView.setBackground(bg);

        int snackTextId = activity.getResources().getIdentifier(
                "snackbar_text", "id", activity.getPackageName());
        TextView tv = (snackTextId != 0) ? snackView.findViewById(snackTextId) : null;
        if (tv != null) {
            tv.setTextColor(Color.WHITE);
            tv.setMaxLines(3);
        }

        snackbar.setActionTextColor(Color.WHITE);
        snackbar.setAction(actionLabel, v -> {
            if (onActionClick != null) {
                onActionClick.onClick(v);
            }
        });
        snackbar.show();
    }

    private static View buildView(
            Context context,
            Type type,
            @Nullable String heading,
            String message,
            @Nullable String actionLabel,
            boolean showAction
    ) {
        LayoutInflater inflater = LayoutInflater.from(context);
        View root = inflater.inflate(R.layout.view_nexus_toast, null, false);

        LinearLayout toastRoot = root.findViewById(R.id.toastRoot);
        View accentBar = root.findViewById(R.id.toastAccentBar);
        FrameLayout iconBadge = root.findViewById(R.id.toastIconBadge);
        TextView iconText = root.findViewById(R.id.toastIconText);
        TextView tvHeading = root.findViewById(R.id.toastHeading);
        TextView tvMessage = root.findViewById(R.id.toastMessage);
        TextView tvAction = root.findViewById(R.id.toastAction);

        int bgColor = Color.parseColor(type.bgColor);
        int accentColor = Color.parseColor(type.accentColor);
        int borderColor = Color.parseColor(type.borderColor);

        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(bgColor);
        cardBg.setCornerRadius(dp(context, 6));
        cardBg.setStroke(dp(context, 1), borderColor);
        toastRoot.setBackground(cardBg);

        accentBar.setBackgroundColor(accentColor);

        GradientDrawable badgeBg = new GradientDrawable();
        if (type == Type.CAUTION || type == Type.WARNING) {
            badgeBg.setShape(GradientDrawable.RECTANGLE);
            badgeBg.setCornerRadius(dp(context, 4));
        } else {
            badgeBg.setShape(GradientDrawable.OVAL);
        }
        badgeBg.setColor(accentColor);
        iconBadge.setBackground(badgeBg);

        iconText.setText(type.symbol);
        if (type == Type.CAUTION) {
            iconText.setTextColor(Color.parseColor("#111827"));
        } else {
            iconText.setTextColor(Color.WHITE);
        }

        String finalHeading = (heading == null || heading.trim().isEmpty())
                ? type.defaultHeading
                : heading.trim();
        tvHeading.setText(finalHeading);
        tvMessage.setText(message != null ? message : "");

        if (showAction && actionLabel != null && !actionLabel.trim().isEmpty()) {
            tvAction.setText(actionLabel.trim());
            tvAction.setVisibility(View.VISIBLE);
        } else {
            tvAction.setVisibility(View.GONE);
        }

        // จำกัดความกว้างให้มี margin ซ้าย-ขวาเวลาใช้ FILL_HORIZONTAL
        int margin = dp(context, 12);
        ViewGroup.MarginLayoutParams lp = new ViewGroup.MarginLayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.setMargins(margin, 0, margin, 0);
        toastRoot.setLayoutParams(lp);

        return root;
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
