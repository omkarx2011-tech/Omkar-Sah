# Maya – The Hunter AI Personal Assistant

Maya ek smart, personalized Android AI Assistant hai jo Google Gemini AI dwara powered hai. Yeh Hindi, Hinglish aur English samajhti aur bolti hai.

---

## 🌟 Features
1. **🎙️ Maya Voice (Live Speech Recognition & TTS)**:
   - Real-time Hindi & English speech-to-text via Android `SpeechRecognizer`.
   - Text-To-Speech (TTS) natural Hindi/English voice playback.
2. **💬 Maya AI Chat (Google Gemini Powered)**:
   - Direct Gemini API integration ya Python FastAPI backend ke zariye fast intelligence.
   - Smart offline conversational fallback mode agar internet ya API key na ho.
3. **📝 Yaadein (Persistent Memory & Journal)**:
   - SharedPreferences-based persistent memory system jo app band hone ke baad bhi notes save rakhta hai.
4. **📷 Maya Vision / Scanner**:
   - Camera & object detection interface.
5. **⚙️ In-App Settings**:
   - Direct Gemini API Key enter karne ki suvidha (bina kisi external server ke app chalegi!).
   - Custom backend URL support.

---

## 🚀 APK Build & Install Guide (GitHub Actions)

Kyunki Android Jetpack Compose app ko compile karne ke liye JDK 17, Android SDK 35 aur Gradle ki zaroorat hoti hai, GitHub Actions cloud runner 2 minute mein bilkul free mein APK generate karke deta hai.

### Step 1: GitHub par Repo banakar Push karein
Apne GitHub account par ek naya repository banayein (e.g. `maya-assistant`), phir Termux mein run karein:

```bash
cd /data/user/0/com.termux/files/home/.gemini/antigravity-cli/scratch/maya_assistant

# Apna GitHub repo URL yahan replace karein:
git remote add origin https://github.com/YOUR_USERNAME/maya-assistant.git
git push -u origin main
```

### Step 2: Automatic APK Build
1. GitHub repo par jaakar **Actions** tab par click karein.
2. `Build Maya AI Assistant APK` workflow automatically start ho jayega (~2 minutes).
3. Build complete hone par **Artifacts** section se `Maya-AI-Assistant-APK` zip download karein.

### Step 3: Phone par Install karein
Download ki hui `.apk` file ko Termux se 1 click mein install karein:
```bash
bash install_apk.sh /sdcard/Download/Maya-AI-Assistant.apk
```
Screen par Android Package Installer pop-up aayega, **Install** par tap karein!

---

## 🐍 Optional: Termux Backend Setup (Python)

Agar aap local backend server chalana chahte hain:
```bash
cd /data/user/0/com.termux/files/home/.gemini/antigravity-cli/scratch/maya_assistant/backend
pip install -r requirements.txt
export GEMINI_API_KEY="your_api_key_here"
python main.py
```
App ke Settings mein Server URL `http://127.0.0.1:8000` set karein.
