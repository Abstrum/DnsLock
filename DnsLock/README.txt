1. Build: push this folder to a GitHub repo, open Actions > Build APK, download DnsLock-apk.
   (Or open the folder in Android Studio and Build APK.)
2. Install the APK, then from a computer with USB debugging on:
   adb shell pm grant com.dos.dnslock android.permission.WRITE_SECURE_SETTINGS
3. Open DNS Lock, check the hostname, tap Lock DNS, then Allow unrestricted battery.
4. Settings > Battery > Background usage limits: add DNS Lock to "Never auto sleeping apps".
