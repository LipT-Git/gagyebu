package com.lipt.gagyebu;

import java.util.Calendar;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 카드 결제 문자·알림에서 금액, 가맹점, 날짜를 읽습니다. 결제 내용이 아니면 null. */
public class PayParser {
    public static class Pay {
        public long amt;
        public String merchant = "";
        public String date;
        public boolean cancel;
        public String raw;
    }

    static final Pattern AMT = Pattern.compile("([0-9]{1,3}(?:,[0-9]{3})+|[0-9]+)\\s*원");
    static final Pattern MD = Pattern.compile("(?<![0-9])(\\d{1,2})/(\\d{1,2})(?![0-9])");
    static final Pattern TM = Pattern.compile("(?<![0-9])(\\d{1,2}):(\\d{2})(?![0-9])");
    static final String[] SKIP_BEFORE = {"누적", "잔액", "잔여", "한도", "포인트"};
    static final String[] CUT = {"누적", "잔액", "잔여", "한도"};

    public static Pay parse(String text, long when) {
        if (text == null) return null;
        String t = text.replace("[Web발신]", "").replace("\r", "").trim();
        if (!(t.contains("승인") || t.contains("결제") || t.contains("사용"))) return null;

        long amt = 0;
        Matcher m = AMT.matcher(t);
        while (m.find()) {
            String before = t.substring(Math.max(0, m.start() - 6), m.start());
            boolean skip = false;
            for (String s : SKIP_BEFORE) if (before.contains(s)) skip = true;
            if (skip) continue;
            try { amt = Long.parseLong(m.group(1).replace(",", "")); } catch (NumberFormatException e) { amt = 0; }
            if (amt > 0) break;
        }
        if (amt <= 0) return null;

        Pay p = new Pay();
        p.amt = amt;
        p.raw = text.trim();
        p.cancel = t.contains("취소");

        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(when);
        int y = c.get(Calendar.YEAR), mo = c.get(Calendar.MONTH) + 1, d = c.get(Calendar.DAY_OF_MONTH);
        Matcher md = MD.matcher(t);
        if (md.find()) {
            int mm = Integer.parseInt(md.group(1)), dd = Integer.parseInt(md.group(2));
            if (mm >= 1 && mm <= 12 && dd >= 1 && dd <= 31) {
                if (mm > mo) y--; // 1월에 받은 12월 결제
                mo = mm; d = dd;
            }
        }
        p.date = String.format(Locale.US, "%04d-%02d-%02d", y, mo, d);

        // 가맹점: 시각 뒤에 오는 첫 글자 덩어리
        Matcher tm = TM.matcher(t);
        if (tm.find()) {
            for (String line : t.substring(tm.end()).split("\n")) {
                String s = line;
                for (String k : CUT) { int i = s.indexOf(k); if (i >= 0) s = s.substring(0, i); }
                Matcher am = AMT.matcher(s);
                if (am.find()) s = s.substring(0, am.start());
                s = s.replaceAll("^[\\s|,·:()\\-]+|[\\s|,·:()\\-]+$", "");
                if (s.isEmpty() || s.equals("일시불") || s.matches("\\d+개월")) continue;
                p.merchant = s.length() > 30 ? s.substring(0, 30) : s;
                break;
            }
        }
        return p;
    }
}
