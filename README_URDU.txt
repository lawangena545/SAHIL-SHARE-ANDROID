SAHIL SHARE Android v1.5.1
Created by SAHIL

یہ Android app source project ہے، APK نہیں۔ APK مفت GitHub Actions سے بنے گا۔

اہم:
1) Backend الگ سے اسی موبائل/ڈیوائس پر چلنا ضروری ہے جس پر فائلیں محفوظ ہوں گی۔
2) Backend کا port 8001 ہے۔ دونوں فون ایک ہی Wi-Fi یا hotspot پر ہوں۔
3) پہلے Server Phone پر backend چلائیں اور ایپ میں اس کا http://IP:8001 لکھ کر QR بنائیں۔
4) دوسرے فون پر QR اسکین کریں۔ Pairing کامیاب ہونے کے بعد فائل بھیجیں یا فائلیں دیکھیں۔
5) یہ ابتدائی debug build ہے؛ اصل دو فونز پر مکمل عملی ٹیسٹ ابھی باقی ہے۔

مفت APK build:
GitHub repository میں اس پورے فولڈر کے اندر موجود تمام فائلیں upload کریں۔
.github/workflows/android.yml پہلے سے موجود ہے۔ GitHub کے Actions tab میں
Build SAHIL SHARE APK کھولیں، Run workflow دبائیں۔ کامیاب build کے بعد
SAHIL-SHARE-APK artifact download کریں۔
