package com.lipt.gagyebu;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import org.json.JSONObject;

import java.text.NumberFormat;
import java.util.Locale;

/** 결제 내용을 읽으면 "가계부에 기록하기" 알림을 띄웁니다. */
public class Notifier {
    static final String CH = "pay";

    public static void handle(Context ctx, String text, long when, boolean dedupe) {
        PayParser.Pay p = PayParser.parse(text, when);
        if (p == null) return;

        // 같은 결제가 문자와 카드사 앱 알림으로 두 번 와도 한 번만 알립니다
        if (dedupe) {
            SharedPreferences sp = ctx.getSharedPreferences("dedupe", Context.MODE_PRIVATE);
            String key = p.amt + "|" + p.date + "|" + p.cancel;
            long now = System.currentTimeMillis();
            if (key.equals(sp.getString("key", "")) && now - sp.getLong("at", 0) < 3 * 60 * 1000) return;
            sp.edit().putString("key", key).putLong("at", now).apply();
        }

        String json;
        try {
            JSONObject o = new JSONObject();
            o.put("amt", p.amt);
            o.put("memo", p.merchant);
            o.put("date", p.date);
            o.put("cancel", p.cancel);
            o.put("raw", p.raw);
            json = o.toString();
        } catch (Exception e) {
            return;
        }

        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm.getNotificationChannel(CH) == null) {
            NotificationChannel ch = new NotificationChannel(CH, "결제 알림", NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("결제 문자를 받으면 가계부에 기록하라고 알려 줍니다");
            nm.createNotificationChannel(ch);
        }

        int id = (int) (System.currentTimeMillis() % Integer.MAX_VALUE);
        Intent i = new Intent(ctx, MainActivity.class)
                .putExtra("pay", json)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi = PendingIntent.getActivity(ctx, id, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String amt = NumberFormat.getInstance(Locale.KOREA).format(p.amt) + "원";
        String title = (p.cancel ? "결제 취소 " : "") + amt + (p.merchant.isEmpty() ? "" : " · " + p.merchant);
        Notification n = new Notification.Builder(ctx, CH)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(title)
                .setContentText("눌러서 가계부에 기록하기")
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setCategory(Notification.CATEGORY_REMINDER)
                .build();
        try {
            nm.notify(id, n);
        } catch (SecurityException ignored) {
            // 알림 권한이 꺼져 있으면 보이지 않습니다
        }
    }
}
