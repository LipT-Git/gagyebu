# 가계부

PC 웹과 갤럭시 앱에서 함께 쓰는 가계부입니다.

- 웹: https://lipt-git.github.io/gagyebu/ (Firebase 로그인, Firestore 동기화)
- 앱: [최신 APK 내려받기](https://github.com/LipT-Git/gagyebu/releases/latest/download/gagyebu.apk). 같은 웹 화면을 띄우고, 결제 문자나 카드사 앱 알림을 읽어 "가계부에 기록하기" 알림을 띄웁니다. 문자와 알림 내용은 휴대폰 밖으로 보내지 않습니다.

## 구성
- `index.html`, `firebase-config.js`: 웹 가계부
- `firestore.rules`: Firestore 보안 규칙 (본인 데이터만 읽고 쓰기)
- `android/`: 안드로이드 앱 (Java, 외부 라이브러리 없음)
- `.github/workflows/android.yml`: `android/`가 바뀌면 APK를 빌드해 릴리스에 올립니다. 서명 키는 저장소 비밀값 `KEYSTORE_B64`, `KEYSTORE_PASS`에 있습니다.
