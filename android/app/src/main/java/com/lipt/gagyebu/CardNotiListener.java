package com.lipt.gagyebu;

import android.Manifest;
import android.app.Notification;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.util.Arrays;
import java.util.List;

/** 카드사 앱의 결제 알림을 읽습니다. 알림 내용은 기기 밖으로 보내지 않습니다. */
public class CardNotiListener extends NotificationListenerService {
    static final List<String> MESSAGING = Arrays.asList(
            "com.samsung.android.messaging", "com.google.android.apps.messaging");

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        String pkg = sbn.getPackageName();
        if (pkg.equals(getPackageName())) return;
        // 문자 권한이 있으면 문자는 SmsReceiver가 처리합니다
        if (MESSAGING.contains(pkg) && checkSelfPermission(Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED) return;
        Notification n = sbn.getNotification();
        if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;
        Bundle e = n.extras;
        if (e == null) return;
        CharSequence title = e.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence big = e.getCharSequence(Notification.EXTRA_BIG_TEXT);
        CharSequence txt = e.getCharSequence(Notification.EXTRA_TEXT);
        String body = big != null ? big.toString() : (txt != null ? txt.toString() : "");
        if (body.isEmpty()) return;
        Notifier.handle(this, (title != null ? title + "\n" : "") + body, sbn.getPostTime(), true);
    }
}
