#!/data/data/com.termux/files/usr/bin/bash
# Maya AI Assistant - APK Installer script for Termux

APK_FILE="${1:-Maya-AI-Assistant.apk}"

if [ ! -f "$APK_FILE" ]; then
    # Check common download locations
    if [ -f "$HOME/downloads/$APK_FILE" ]; then
        APK_FILE="$HOME/downloads/$APK_FILE"
    elif [ -f "/sdcard/Download/$APK_FILE" ]; then
        APK_FILE="/sdcard/Download/$APK_FILE"
    elif [ -f "./output_apk/$APK_FILE" ]; then
        APK_FILE="./output_apk/$APK_FILE"
    else
        echo "❌ APK file nahi mili: $APK_FILE"
        echo "GitHub Actions se APK download karne ke baad is command se install karein:"
        echo "  bash install_apk.sh /sdcard/Download/Maya-AI-Assistant.apk"
        exit 1
    fi
fi

echo "🚀 Installing Maya AI Assistant APK: $APK_FILE"
termux-open "$APK_FILE"
echo "✅ Android Package Installer open ho gaya hai. Screen par 'Install' par tap karein!"
