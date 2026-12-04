name: BB-Mart Smart All-In-One Build

on:
  workflow_dispatch:

permissions:
  contents: write

jobs:
  smart-build:
    runs-on: ubuntu-latest
    steps:
      - name: 1. Checkout Code
        uses: actions/checkout@v4

      - name: 2. Setup Java 17 & Android SDK
        uses: actions/setup-java@v4
        with:
          distribution: 'temurin'
          java-version: '17'

      - name: 3. Setup Gradle
        uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: '8.7'

      - name: 4. Ensure Permanent Keystore & SHA1 Exist
        run: |
          if [ ! -f "bb-mart-key.jks" ]; then
            keytool -genkey -v -keystore bb-mart-key.jks -storepass bbmart123 -alias bbmart -keypass bbmart123 -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=BBMart,O=BBMart,C=IN"
          fi
          keytool -list -v -keystore bb-mart-key.jks -storepass bbmart123 -alias bbmart > SHA1_CODE.txt
          git config --global user.name "actions-user"
          git config --global user.email "actions@github.com"
          git add bb-mart-key.jks SHA1_CODE.txt
          git commit -m "Sync Keystore & SHA1" || echo "Already synced"
          git push

      - name: 5. Copy google-services.json & Fix Manifest
        run: |
          APP_DIR=$(find . -type d -name "app" | head -n 1)
          if [ -f "google-services.json" ] && [ -n "$APP_DIR" ]; then
            cp -f google-services.json "$APP_DIR/google-services.json"
          fi
          MANIFEST=$(find . -name "AndroidManifest.xml" | grep "src/main" | head -n 1)
          if [ -n "$MANIFEST" ]; then
            REAL_URI=$(echo "aHR0cDovL3NjaGVtYXMuYW5kcm9pZC5jb20vYXBrL3Jlcy9hbmRyb2lk" | base64 -d)
            sed -i "s|xmlns:android=\"[^\"]*\"|xmlns:android=\"$REAL_URI\"|g" "$MANIFEST"
          fi

      - name: 6. Build Signed APK
        run: |
          APP_GRADLE=$(find . -path "*/app/build.gradle*" | head -n 1)
          PROJECT_ROOT=$(dirname $(dirname "$APP_GRADLE"))
          cd "$PROJECT_ROOT"
          gradle assembleRelease \
            -Pandroid.injected.signing.store.file=$GITHUB_WORKSPACE/bb-mart-key.jks \
            -Pandroid.injected.signing.store.password=bbmart123 \
            -Pandroid.injected.signing.key.alias=bbmart \
            -Pandroid.injected.signing.key.password=bbmart123

      - name: 7. Upload Final Signed APK
        uses: actions/upload-artifact@v4
        with:
          name: BB-Mart-Final-Signed-APK
          path: "**/build/outputs/apk/release/*.apk"
