package com.lipt.gagyebu;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Telephony;
import android.telephony.SmsMessage;

/** 문자를 받으면 결제 문자인지 확인합니다. 문자는 기기 밖으로 보내지 않습니다. */
public class SmsReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context ctx, Intent intent) {
        if (!Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(intent.getAction())) return;
        SmsMessage[] msgs = Telephony.Sms.Intents.getMessagesFromIntent(intent);
        if (msgs == null || msgs.length == 0) return;
        StringBuilder sb = new StringBuilder();
        for (SmsMessage m : msgs) if (m != null && m.getMessageBody() != null) sb.append(m.getMessageBody());
        Notifier.handle(ctx, sb.toString(), msgs[0].getTimestampMillis(), true);
    }
}
