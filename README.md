# Maya – The Hunter AI (Android starter)

This is the first Android Studio project scaffold based on the supplied UI references.

## Included now
- Kotlin + Jetpack Compose Android shell
- Blue/white rounded neumorphic-inspired UI
- Home, Scan, Voice, Yaadein, Chat tabs
- Navigation drawer
- Android text-to-speech demo
- Session-only journal notes
- FastAPI backend starter with a `/chat` endpoint

## Important status
This is a runnable starter, not yet a finished production assistant. The chat screen currently shows a local placeholder response. Camera capture/analysis, speech recognition, persistent encrypted memory, weather, file uploads, and backend networking still need implementation and testing.

## Open in Android Studio
1. Install Android Studio (current stable) and Android SDK 35.
2. Open this project folder.
3. Let Gradle sync.
4. Run on an Android emulator or device.

## Backend setup
1. Use Python 3.10+.
2. In `backend/`, install `pip install -r requirements.txt`.
3. Set `OPENAI_API_KEY` as a server environment variable. Do not commit it.
4. Run `uvicorn main:app --host 0.0.0.0 --port 8000`.
5. Before connecting a real device, deploy behind HTTPS and add authentication, rate limits, input limits, logging controls, and privacy disclosures.

## Next development milestones
1. Connect Android chat to the backend over HTTPS.
2. Add permission-aware SpeechRecognizer input and streaming/TTS responses.
3. Implement camera capture and image upload with explicit user consent.
4. Add Room database + encrypted storage for user-approved memories.
5. Add file picker, document summarization, settings, onboarding, and account controls.
6. Add tests, accessibility checks, privacy policy, and release signing.

## Personalization
The sample greeting currently says “Omkar”. Replace it with an onboarding profile field before release.
