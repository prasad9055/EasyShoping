EASYSHOPING - STEP 1

Project package: in.ramus.easyshoping
Initial website: https://ramusdiagnostics.in/ecommerce/index.php

Build without Android Studio:
1. Create/sign in to a GitHub account.
2. Create a NEW repository named EasyShoping (Private is fine).
3. Extract this ZIP on your PC.
4. Upload all files and folders inside the EasyShoping folder to the repository root.
   Make sure .github/workflows/android-build.yml is included.
5. Commit the files to the main branch.
6. Open the repository Actions tab.
7. Select "Build EasyShoping APK" and click "Run workflow" if it did not start automatically.
8. Open the completed workflow run and download the "EasyShoping-debug-apk" artifact.
9. Extract the artifact ZIP; install app-debug.apk on your Android phone.

Notes:
- This is a DEBUG APK for private testing, not a Play Store release.
- Do not share GitHub passwords or Google passwords.
- This initial version loads only HTTPS pages on ramusdiagnostics.in inside the app.
- External HTTPS links open in the phone browser.
- Test login, cart, checkout, payment, image upload and order flows before deciding the next changes.
- Google Play publication will need a separately signed release AAB and current Play Console compliance checks.
