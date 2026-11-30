"""
Maya AI Assistant - FastAPI Backend with Google Gemini API
Developed for The Hunter AI
"""
import os
import datetime
from typing import List, Optional
from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel
import httpx
from dotenv import load_dotenv

load_dotenv()

app = FastAPI(title="Maya – The Hunter AI API", version="1.0.0")

# Enable CORS for Android client and web frontends
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

GEMINI_API_KEY = os.getenv("GEMINI_API_KEY") or os.getenv("GOOGLE_API_KEY", "")
GEMINI_MODEL = os.getenv("GEMINI_MODEL", "gemini-1.5-flash")

MAYA_SYSTEM_INSTRUCTION = (
    "Aap Maya hain, The Hunter AI dwara banayi gayi smart aur madadgar personal AI assistant. "
    "Aap Hindi, Hinglish aur English achhe se bolti hain. "
    "Aapka swabhav polite, energetic aur helpful hai. "
    "Short, conversational aur accurate jawab dein jo mobile screen par padhne aur sunne mein aasan ho."
)

class ChatMessage(BaseModel):
    role: str = "user"
    content: str

class ChatRequest(BaseModel):
    message: str
    history: Optional[List[ChatMessage]] = None

class ChatResponse(BaseModel):
    reply: str
    status: str = "success"

@app.get("/health")
def health():
    return {
        "status": "ok",
        "service": "maya-assistant-api",
        "gemini_configured": bool(GEMINI_API_KEY),
        "model": GEMINI_MODEL,
        "server_time": datetime.datetime.now().isoformat()
    }

@app.post("/chat", response_model=ChatResponse)
async def chat(req: ChatRequest):
    user_msg = req.message.strip()
    if not user_msg:
        raise HTTPException(status_code=400, detail="Message cannot be empty")

    api_key = os.getenv("GEMINI_API_KEY") or os.getenv("GOOGLE_API_KEY") or GEMINI_API_KEY

    # If no Gemini API key configured, provide smart built-in responses
    if not api_key:
        lower_msg = user_msg.lower()
        if any(w in lower_msg for w in ["namaste", "hello", "hi", "kaise ho", "kya haal"]):
            reply = "Namaste! Main Maya hoon, aapki personal AI assistant. Main bilkul badhiya hoon, aap bataiye main aaj aapki kya madad kar sakti hoon?"
        elif any(w in lower_msg for w in ["kaun ho", "who are you", "naam kya hai"]):
            reply = "Main Maya hoon — The Hunter AI dwara design ki gayi aapki smart companion! Main sawaalon ke jawab, notes aur daily tasks mein aapki madad karti hoon."
        elif any(w in lower_msg for w in ["time", "samay", "waqt"]):
            current_time = datetime.datetime.now().strftime("%I:%M %p")
            reply = f"Abhi samay ho raha hai: {current_time}."
        elif any(w in lower_msg for w in ["date", "tarikh", "aaj"]):
            today = datetime.datetime.now().strftime("%A, %d %B %Y")
            reply = f"Aaj ki tarikh hai: {today}."
        else:
            reply = (
                f"Aapka sandesh mila: '{user_msg}'.\n"
                "Real AI responses ke liye backend mein GEMINI_API_KEY configure karein, "
                "ya app ke Settings mein apna key enter karein!"
            )
        return ChatResponse(reply=reply, status="offline_fallback")

    # Call Gemini REST API
    url = f"https://generativelanguage.googleapis.com/v1beta/models/{GEMINI_MODEL}:generateContent?key={api_key}"
    
    contents = []
    
    # Add history if provided
    if req.history:
        for h in req.history[-6:]:  # Keep recent context
            role = "user" if h.role == "user" else "model"
            contents.append({"role": role, "parts": [{"text": h.content}]})
            
    contents.append({"role": "user", "parts": [{"text": user_msg}]})

    payload = {
        "systemInstruction": {
            "parts": [{"text": MAYA_SYSTEM_INSTRUCTION}]
        },
        "contents": contents,
        "generationConfig": {
            "temperature": 0.7,
            "maxOutputTokens": 800
        }
    }

    try:
        async with httpx.AsyncClient(timeout=30.0) as client:
            resp = await client.post(url, json=payload)
            if resp.status_code != 200:
                error_detail = resp.text
                return ChatResponse(
                    reply=f"Gemini API se connect karne mein error aaya (Status {resp.status_code}). Kripya apna API key check karein.",
                    status="api_error"
                )
            data = resp.json()
            candidates = data.get("candidates", [])
            if candidates:
                first_cand = candidates[0]
                text = first_cand.get("content", {}).get("parts", [{}])[0].get("text", "")
                return ChatResponse(reply=text.strip(), status="success")
            else:
                return ChatResponse(reply="Maaf kijiye, mujhe koi response nahi mila.", status="empty_response")
    except Exception as e:
        return ChatResponse(reply=f"Error connecting to AI service: {str(e)}", status="exception")

if __name__ == "__main__":
    import uvicorn
    uvicorn.run("main:app", host="0.0.0.0", port=8000, reload=True)
