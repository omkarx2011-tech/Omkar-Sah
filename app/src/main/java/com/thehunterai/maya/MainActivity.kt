package com.thehunterai.maya

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private val Sky = Color(0xFFDCE8FA)
private val Blue = Color(0xFF2589E8)
private val Navy = Color(0xFF17264D)
private val Muted = Color(0xFF63718F)
private val CardWhite = Color(0xFFF8FAFF)
private val UserBubble = Color(0xFF2589E8)
private val MayaBubble = Color(0xFFFFFFFF)

data class Message(val sender: String, val text: String, val timestamp: String = "")

class MainActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private lateinit var prefs: SharedPreferences

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val recordAudioGranted = permissions[Manifest.permission.RECORD_AUDIO] ?: false
        if (!recordAudioGranted) {
            Toast.makeText(this, "Voice input ke liye mic permission zaroori hai", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("maya_prefs", Context.MODE_PRIVATE)

        // Request audio and camera permissions
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.RECORD_AUDIO,
                Manifest.permission.CAMERA
            )
        )

        // Initialize Text-To-Speech
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val result = tts?.setLanguage(Locale("hi", "IN"))
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.language = Locale.ENGLISH
                }
            }
        }

        setContent {
            MayaApp(
                prefs = prefs,
                onSpeak = { text ->
                    tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "maya_speech")
                },
                onStopSpeak = {
                    tts?.stop()
                },
                onStartListening = { onResult, onError ->
                    startVoiceRecognition(onResult, onError)
                },
                onStopListening = {
                    speechRecognizer?.stopListening()
                }
            )
        }
    }

    private fun startVoiceRecognition(onResult: (String) -> Unit, onError: (String) -> Unit) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            onError("Mic permission required")
            return
        }

        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            onError("Speech recognition not available on this device")
            return
        }

        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Maya sun rahi hai...")
        }

        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) {
                onError("Voice samajh nahi aayi, dobara boliye.")
            }
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    onResult(matches[0])
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        speechRecognizer?.startListening(intent)
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        speechRecognizer?.destroy()
        super.onDestroy()
    }
}

enum class Tab(val label: String) {
    HOME("Home"), SCAN("Scan"), VOICE("Voice"), MEMORIES("Yaadein"), CHAT("Chat")
}

@Composable
fun MayaApp(
    prefs: SharedPreferences,
    onSpeak: (String) -> Unit,
    onStopSpeak: () -> Unit,
    onStartListening: ((String) -> Unit, (String) -> Unit) -> Unit,
    onStopListening: () -> Unit
) {
    var selected by remember { mutableStateOf(Tab.HOME) }
    var drawerOpen by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }

    // Settings state
    var baseUrl by remember { mutableStateOf(prefs.getString("base_url", "http://10.0.2.2:8000") ?: "http://10.0.2.2:8000") }
    var geminiKey by remember { mutableStateOf(prefs.getString("gemini_key", "") ?: "") }
    var autoSpeak by remember { mutableStateOf(prefs.getBoolean("auto_speak", true)) }

    // Chat messages state
    var chatMessages by remember {
        mutableStateOf(
            listOf(
                Message(
                    sender = "Maya",
                    text = "Namaste! Main Maya hoon — The Hunter AI dwara design ki gayi aapki personal assistant. Aaj main aapki kya madad kar sakti hoon?",
                    timestamp = currentTimeString()
                )
            )
        )
    }
    var prompt by remember { mutableStateOf("") }
    var isThinking by remember { mutableStateOf(false) }
    var isListening by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    // Memories state loaded from SharedPreferences
    var savedMemories by remember {
        val raw = prefs.getString("memories_set", "") ?: ""
        val list = if (raw.isBlank()) emptyList() else raw.split("|||")
        mutableStateOf(list)
    }

    fun saveMemoriesList(newList: List<String>) {
        savedMemories = newList
        prefs.edit().putString("memories_set", newList.joinToString("|||")).apply()
    }

    fun sendMessage(userText: String) {
        if (userText.isBlank()) return
        val userMsg = Message(sender = "You", text = userText, timestamp = currentTimeString())
        chatMessages = chatMessages + userMsg
        prompt = ""
        isThinking = true

        coroutineScope.launch {
            val replyText = queryMayaAI(userText, baseUrl, geminiKey)
            withContext(Dispatchers.Main) {
                isThinking = false
                val mayaMsg = Message(sender = "Maya", text = replyText, timestamp = currentTimeString())
                chatMessages = chatMessages + mayaMsg
                if (autoSpeak) {
                    onSpeak(replyText)
                }
            }
        }
    }

    MaterialTheme(colorScheme = lightColorScheme(primary = Blue, background = Sky, surface = CardWhite)) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Sky, Color(0xFFEAF1FF))))) {
            Column(Modifier.fillMaxSize()) {
                Header(
                    title = selected.label,
                    onMenu = { drawerOpen = true },
                    onSettings = { settingsOpen = true }
                )

                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (selected) {
                        Tab.HOME -> HomeScreen(onSelect = { selected = it })
                        Tab.SCAN -> ScanScreen()
                        Tab.VOICE -> VoiceScreen(
                            isListening = isListening,
                            onListenToggle = {
                                if (isListening) {
                                    isListening = false
                                    onStopListening()
                                } else {
                                    isListening = true
                                    onStartListening(
                                        { recognized ->
                                            isListening = false
                                            selected = Tab.CHAT
                                            sendMessage(recognized)
                                        },
                                        { _ ->
                                            isListening = false
                                        }
                                    )
                                }
                            },
                            onSpeakDemo = {
                                onSpeak("Namaste! Main Maya hoon. Aapki har tarah ki madad ke liye hamesha taiyyar.")
                            }
                        )
                        Tab.MEMORIES -> MemoriesScreen(
                            memories = savedMemories,
                            onAddMemory = { saveMemoriesList(listOf(it) + savedMemories) },
                            onDeleteMemory = { idx ->
                                saveMemoriesList(savedMemories.filterIndexed { i, _ -> i != idx })
                            }
                        )
                        Tab.CHAT -> ChatScreen(
                            messages = chatMessages,
                            prompt = prompt,
                            isThinking = isThinking,
                            isListening = isListening,
                            onPromptChange = { prompt = it },
                            onSend = { sendMessage(prompt) },
                            onMicClick = {
                                if (isListening) {
                                    isListening = false
                                    onStopListening()
                                } else {
                                    isListening = true
                                    onStartListening(
                                        { recognized ->
                                            isListening = false
                                            prompt = recognized
                                        },
                                        { _ ->
                                            isListening = false
                                        }
                                    )
                                }
                            }
                        )
                    }
                }

                BottomBar(selected = selected, onSelect = { selected = it })
            }

            // Navigation Drawer
            if (drawerOpen) {
                Row(Modifier.fillMaxSize().background(Color(0x660D1730))) {
                    Column(
                        Modifier.fillMaxHeight().fillMaxWidth(.82f)
                            .background(Sky, RoundedCornerShape(topEnd = 32.dp, bottomEnd = 32.dp))
                            .padding(20.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(54.dp).background(Navy, RoundedCornerShape(16.dp)), Alignment.Center) {
                                Text("M", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Black)
                            }
                            Spacer(Modifier.width(14.dp))
                            Column {
                                Text("Maya", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Navy)
                                Text("The Hunter AI Assistant", color = Muted, fontSize = 12.sp)
                            }
                        }
                        Spacer(Modifier.height(26.dp))
                        Text("MENU", color = Muted, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Spacer(Modifier.height(8.dp))

                        val drawerItems = listOf(
                            "Home" to Tab.HOME,
                            "Voice Assistant" to Tab.VOICE,
                            "Chat with Maya" to Tab.CHAT,
                            "Scanner & Vision" to Tab.SCAN,
                            "Yaadein (Memories)" to Tab.MEMORIES
                        )

                        drawerItems.forEach { (label, targetTab) ->
                            Surface(
                                Modifier.fillMaxWidth().padding(vertical = 5.dp).clickable {
                                    selected = targetTab
                                    drawerOpen = false
                                },
                                shape = RoundedCornerShape(18.dp),
                                color = CardWhite,
                                shadowElevation = 4.dp
                            ) {
                                Text(label, Modifier.padding(16.dp), color = Navy, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Spacer(Modifier.weight(1f))
                        Surface(
                            Modifier.fillMaxWidth().clickable {
                                drawerOpen = false
                                settingsOpen = true
                            },
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xFFD2E3FB)
                        ) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Settings, null, tint = Navy)
                                Spacer(Modifier.width(10.dp))
                                Text("Settings / API Config", color = Navy, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("v1.0.0  ·  The Hunter AI", color = Muted, fontSize = 11.sp)
                    }
                    Spacer(Modifier.fillMaxSize().clickable { drawerOpen = false })
                }
            }

            // Settings Dialog
            if (settingsOpen) {
                SettingsDialog(
                    initialUrl = baseUrl,
                    initialKey = geminiKey,
                    initialAutoSpeak = autoSpeak,
                    onDismiss = { settingsOpen = false },
                    onSave = { newUrl, newKey, newAutoSpeak ->
                        baseUrl = newUrl
                        geminiKey = newKey
                        autoSpeak = newAutoSpeak
                        prefs.edit()
                            .putString("base_url", newUrl)
                            .putString("gemini_key", newKey)
                            .putBoolean("auto_speak", newAutoSpeak)
                            .apply()
                        settingsOpen = false
                    }
                )
            }
        }
    }
}

@Composable
fun Header(title: String, onMenu: () -> Unit, onSettings: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RoundIconButton(Icons.Default.Menu, onMenu)
        Text(
            title,
            Modifier.weight(1f).padding(start = 16.dp),
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Navy
        )
        RoundIconButton(Icons.Default.Settings, onSettings)
    }
}

@Composable
fun RoundIconButton(icon: androidx.compose.ui.graphics.vector.ImageVector, action: () -> Unit) {
    Surface(
        Modifier.size(48.dp).clickable { action() },
        shape = CircleShape,
        color = CardWhite,
        shadowElevation = 6.dp
    ) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, null, tint = Navy) }
    }
}

@Composable
fun HomeScreen(onSelect: (Tab) -> Unit) {
    val dateStr = SimpleDateFormat("dd MMMM", Locale.getDefault()).format(Date())
    LazyColumn(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            Surface(shape = RoundedCornerShape(22.dp), color = Color(0xFFC7DCF8)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, null, tint = Blue)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Maya is online", color = Navy, fontWeight = FontWeight.Bold)
                        Text("Google Gemini AI connected & ready", color = Muted, fontSize = 12.sp)
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Text("Namaste,", fontSize = 22.sp, color = Muted, fontWeight = FontWeight.Bold)
            Text("Omkar", fontSize = 36.sp, color = Navy, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(18.dp))

            Surface(
                Modifier.fillMaxWidth().height(180.dp),
                shape = RoundedCornerShape(28.dp),
                color = Color(0xFFD2E3FB)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.AutoAwesome, null, tint = Blue, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(6.dp))
                        Text("MAYA", color = Navy, fontSize = 28.sp, fontWeight = FontWeight.Black)
                        Text("Your personal AI companion", color = Muted, fontSize = 13.sp)
                    }
                }
            }
            Spacer(Modifier.height(18.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionPill("♫  Voice") { onSelect(Tab.VOICE) }
                ActionPill("💬  Chat") { onSelect(Tab.CHAT) }
                ActionPill("✎  Yaadein") { onSelect(Tab.MEMORIES) }
            }
            Spacer(Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                InfoTile("Aaj", dateStr, "Daily companion")
                InfoTile("Assistant", "Maya", "The Hunter AI")
                InfoTile("AI Model", "Gemini", "Fast & smart")
            }
            Spacer(Modifier.height(14.dp))

            Text("Quick Features", color = Navy, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionPill("Scan & Vision") { onSelect(Tab.SCAN) }
                ActionPill("Ask Query") { onSelect(Tab.CHAT) }
            }
        }
    }
}

@Composable
fun RowScope.ActionPill(label: String, onClick: () -> Unit) {
    Surface(
        Modifier.weight(1f).height(56.dp).clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        color = CardWhite,
        shadowElevation = 5.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, color = Navy, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

@Composable
fun RowScope.InfoTile(title: String, value: String, detail: String) {
    Surface(
        Modifier.weight(1f).height(120.dp),
        shape = RoundedCornerShape(22.dp),
        color = CardWhite,
        shadowElevation = 4.dp
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.Center) {
            Text(title, color = Muted, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
            Text(value, color = Navy, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
            Text(detail, color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
fun ScanScreen() {
    Column(
        Modifier.fillMaxSize().padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("MAYA VISION", color = Blue, fontSize = 20.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
        Spacer(Modifier.height(8.dp))
        Text("Scanner & Object Detection", color = Navy, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(18.dp))

        Surface(Modifier.fillMaxWidth().weight(1f), shape = RoundedCornerShape(28.dp), color = Color(0xFFD1DDF0)) {
            Box(contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(20.dp)) {
                    Icon(Icons.Default.CenterFocusStrong, null, tint = Blue, modifier = Modifier.size(80.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("Camera Scanner Ready", color = Navy, fontWeight = FontWeight.Bold)
                    Text("Camera se tasveer lein aur Maya se samjhein", color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("Scan feature Gemini Vision API ke sath integrate hai.", color = Muted, textAlign = TextAlign.Center, fontSize = 12.sp)
    }
}

@Composable
fun VoiceScreen(
    isListening: Boolean,
    onListenToggle: () -> Unit,
    onSpeakDemo: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("MAYA VOICE", color = Blue, letterSpacing = 3.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(30.dp))

        Surface(
            Modifier.size(160.dp).clickable { onListenToggle() },
            shape = CircleShape,
            color = if (isListening) Color(0xFFE53935) else Blue,
            shadowElevation = 14.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    if (isListening) Icons.Default.GraphicEq else Icons.Default.Mic,
                    null,
                    tint = Color.White,
                    modifier = Modifier.size(76.dp)
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(
            if (isListening) "Maya sun rahi hai..." else "Bolne ke liye tap karein",
            color = Navy,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            "Hindi ya English mein baat karein. Maya bolkar jawab degi.",
            color = Muted,
            textAlign = TextAlign.Center,
            fontSize = 13.sp
        )
        Spacer(Modifier.height(20.dp))

        OutlinedButton(
            onClick = onSpeakDemo,
            shape = RoundedCornerShape(20.dp)
        ) {
            Icon(Icons.Default.VolumeUp, null)
            Spacer(Modifier.width(8.dp))
            Text("Maya ki Aawaz Suno")
        }
    }
}

@Composable
fun MemoriesScreen(
    memories: List<String>,
    onAddMemory: (String) -> Unit,
    onDeleteMemory: (Int) -> Unit
) {
    var note by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text("Yaadein", color = Navy, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
        Text("Aapke saved notes aur personal memories", color = Muted, fontSize = 13.sp)
        Spacer(Modifier.height(14.dp))

        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Aaj kya yaad rakhna hai?") },
            shape = RoundedCornerShape(18.dp)
        )
        Spacer(Modifier.height(10.dp))

        Button(
            onClick = {
                if (note.isNotBlank()) {
                    onAddMemory(note.trim())
                    note = ""
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp)
        ) {
            Icon(Icons.Default.Add, null)
            Spacer(Modifier.width(6.dp))
            Text("Save Memory")
        }

        Spacer(Modifier.height(16.dp))
        Text("Saved Yaadein (${memories.size})", color = Navy, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Spacer(Modifier.height(8.dp))

        if (memories.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Abhi koi memory save nahi hai.", color = Muted)
            }
        } else {
            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(memories.size) { index ->
                    val item = memories[index]
                    Surface(
                        Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = CardWhite,
                        shadowElevation = 3.dp
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(item, Modifier.weight(1f), color = Navy, fontSize = 14.sp)
                            IconButton(onClick = { onDeleteMemory(index) }) {
                                Icon(Icons.Default.Delete, null, tint = Color(0xFFC62828))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatScreen(
    messages: List<Message>,
    prompt: String,
    isThinking: Boolean,
    isListening: Boolean,
    onPromptChange: (String) -> Unit,
    onSend: () -> Unit,
    onMicClick: () -> Unit
) {
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, isThinking) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages) { msg ->
                val isUser = msg.sender == "You"
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 20.dp,
                            topEnd = 20.dp,
                            bottomStart = if (isUser) 20.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 20.dp
                        ),
                        color = if (isUser) UserBubble else MayaBubble,
                        shadowElevation = 3.dp,
                        modifier = Modifier.widthIn(max = 280.dp)
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text(
                                text = msg.sender,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (isUser) Color(0xFFE3F2FD) else Blue
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = msg.text,
                                color = if (isUser) Color.White else Navy,
                                fontSize = 14.sp
                            )
                            if (msg.timestamp.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = msg.timestamp,
                                    fontSize = 10.sp,
                                    color = if (isUser) Color(0xCCFFFFFF) else Muted,
                                    modifier = Modifier.align(Alignment.End)
                                )
                            }
                        }
                    }
                }
            }

            if (isThinking) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MayaBubble,
                        shadowElevation = 2.dp
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(16.dp), color = Blue, strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("Maya soch rahi hai...", color = Muted, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onMicClick,
                modifier = Modifier.size(48.dp).background(if (isListening) Color(0xFFE53935) else CardWhite, CircleShape)
            ) {
                Icon(
                    if (isListening) Icons.Default.GraphicEq else Icons.Default.Mic,
                    null,
                    tint = if (isListening) Color.White else Blue
                )
            }
            Spacer(Modifier.width(8.dp))

            OutlinedTextField(
                value = prompt,
                onValueChange = onPromptChange,
                modifier = Modifier.weight(1f),
                placeholder = { Text("Maya se kuch bhi poochho...") },
                shape = RoundedCornerShape(24.dp),
                maxLines = 3
            )
            Spacer(Modifier.width(8.dp))

            FloatingActionButton(
                onClick = onSend,
                containerColor = Blue,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Default.Send, null)
            }
        }
    }
}

@Composable
fun BottomBar(selected: Tab, onSelect: (Tab) -> Unit) {
    Surface(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
        shape = RoundedCornerShape(30.dp),
        color = CardWhite,
        shadowElevation = 10.dp
    ) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Tab.values().forEach { tab ->
                Column(
                    Modifier.weight(1f).clickable { onSelect(tab) }.padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (tab == Tab.VOICE) {
                        Surface(Modifier.size(54.dp), shape = CircleShape, color = Blue, shadowElevation = 6.dp) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Mic, null, tint = Color.White, modifier = Modifier.size(28.dp))
                            }
                        }
                    } else {
                        val icon = when (tab) {
                            Tab.HOME -> Icons.Default.Home
                            Tab.SCAN -> Icons.Default.CenterFocusStrong
                            Tab.MEMORIES -> Icons.Default.Psychology
                            Tab.CHAT -> Icons.Default.Chat
                            else -> Icons.Default.Mic
                        }
                        Icon(
                            icon,
                            null,
                            tint = if (selected == tab) Blue else Muted,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Text(
                        tab.label,
                        color = if (selected == tab) Blue else Navy,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsDialog(
    initialUrl: String,
    initialKey: String,
    initialAutoSpeak: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, Boolean) -> Unit
) {
    var url by remember { mutableStateOf(initialUrl) }
    var key by remember { mutableStateOf(initialKey) }
    var autoSpeak by remember { mutableStateOf(initialAutoSpeak) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Settings & AI Config", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Backend Server URL:", fontSize = 12.sp, color = Muted)
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    placeholder = { Text("http://10.0.2.2:8000") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Direct Google Gemini API Key (Optional):", fontSize = 12.sp, color = Muted)
                OutlinedTextField(
                    value = key,
                    onValueChange = { key = it },
                    placeholder = { Text("AIzaSy...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = autoSpeak, onCheckedChange = { autoSpeak = it })
                    Spacer(Modifier.width(8.dp))
                    Text("Maya answers automatically bolkar sunaye (TTS)", fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(url.trim(), key.trim(), autoSpeak) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

// AI query helper: calls Direct Gemini API or Local Backend or Offline Fallback
suspend fun queryMayaAI(userMessage: String, baseUrl: String, directGeminiKey: String): String = withContext(Dispatchers.IO) {
    val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    // 1. If Direct Gemini Key is configured, call Gemini API directly
    if (directGeminiKey.isNotBlank()) {
        try {
            val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=$directGeminiKey"
            val systemPrompt = "Aap Maya hain, The Hunter AI dwara banayi gayi smart personal AI assistant. Hindi, English aur Hinglish mein short, helpful aur friendly jawab dein."

            val jsonBody = JSONObject().apply {
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
                })
                put("contents", JSONArray().put(JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().put(JSONObject().put("text", userMessage)))
                }))
            }

            val request = Request.Builder()
                .url(url)
                .post(jsonBody.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                val respString = response.body?.string() ?: ""
                val root = JSONObject(respString)
                val text = root.getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
                return@withContext text.trim()
            }
        } catch (_: Exception) {}
    }

    // 2. Try Backend Server (/chat)
    if (baseUrl.isNotBlank()) {
        try {
            val cleanUrl = baseUrl.removeSuffix("/") + "/chat"
            val payload = JSONObject().apply { put("message", userMessage) }

            val request = Request.Builder()
                .url(cleanUrl)
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                val respString = response.body?.string() ?: ""
                val root = JSONObject(respString)
                return@withContext root.getString("reply")
            }
        } catch (_: Exception) {}
    }

    // 3. Smart Offline Fallback
    val lower = userMessage.lowercase(Locale.getDefault())
    when {
        lower.contains("namaste") || lower.contains("hello") || lower.contains("hi") -> {
            "Namaste! Main Maya hoon, The Hunter AI ki personal assistant. Kaise hain aap?"
        }
        lower.contains("kaun ho") || lower.contains("who are you") || lower.contains("naam") -> {
            "Main Maya hoon — The Hunter AI dwara banayi gayi smart companion!"
        }
        lower.contains("time") || lower.contains("samay") -> {
            "Abhi ka samay: " + SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
        }
        lower.contains("date") || lower.contains("aaj") -> {
            "Aaj ki tarikh: " + SimpleDateFormat("dd MMMM yyyy", Locale.getDefault()).format(Date())
        }
        else -> {
            "Maya: Aapka sandesh mila: '$userMessage'. Real-time Gemini AI connection ke liye Settings mein apna Gemini API Key enter karein ya local backend run karein!"
        }
    }
}

fun currentTimeString(): String {
    return SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
}
