package com.smerch.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private val Ink = Color(0xFF111116)
private val Panel = Color(0xFF1D1D25)
private val Red = Color(0xFFE34242)

data class ChatMessage(val text: String, val fromUser: Boolean)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SmerchApp() }
    }
}

@Composable
private fun SmerchMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val body = Path().apply {
            moveTo(w * 0.22f, h * 0.78f)
            cubicTo(w * 0.04f, h * 0.63f, w * 0.10f, h * 0.34f, w * 0.30f, h * 0.24f)
            cubicTo(w * 0.39f, h * 0.02f, w * 0.70f, h * 0.04f, w * 0.78f, h * 0.27f)
            cubicTo(w * 0.99f, h * 0.39f, w * 0.94f, h * 0.69f, w * 0.75f, h * 0.81f)
            cubicTo(w * 0.59f, h * 0.94f, w * 0.37f, h * 0.93f, w * 0.22f, h * 0.78f)
            close()
        }
        drawPath(body, Color(0xFF08080B))
        val leftHorn = Path().apply {
            moveTo(w * 0.28f, h * 0.34f)
            cubicTo(w * 0.13f, h * 0.22f, w * 0.17f, h * 0.08f, w * 0.35f, h * 0.15f)
            cubicTo(w * 0.30f, h * 0.20f, w * 0.29f, h * 0.27f, w * 0.38f, h * 0.31f)
            close()
        }
        val rightHorn = Path().apply {
            moveTo(w * 0.65f, h * 0.31f)
            cubicTo(w * 0.73f, h * 0.10f, w * 0.91f, h * 0.13f, w * 0.83f, h * 0.34f)
            cubicTo(w * 0.79f, h * 0.39f, w * 0.73f, h * 0.36f, w * 0.65f, h * 0.40f)
            close()
        }
        drawPath(leftHorn, Color(0xFF08080B))
        drawPath(rightHorn, Color(0xFF08080B))
        drawCircle(Color(0x66E34242), w * 0.105f, Offset(w * 0.40f, h * 0.51f))
        drawCircle(Color(0x66E34242), w * 0.105f, Offset(w * 0.66f, h * 0.51f))
        drawCircle(Red, w * 0.060f, Offset(w * 0.40f, h * 0.51f))
        drawCircle(Red, w * 0.060f, Offset(w * 0.66f, h * 0.51f))
        drawCircle(Color.White, w * 0.018f, Offset(w * 0.42f, h * 0.49f))
        drawCircle(Color.White, w * 0.018f, Offset(w * 0.68f, h * 0.49f))
        val tail = Path().apply {
            moveTo(w * 0.54f, h * 0.80f)
            cubicTo(w * 0.52f, h * 0.94f, w * 0.34f, h * 0.98f, w * 0.20f, h * 0.90f)
            cubicTo(w * 0.34f, h * 0.94f, w * 0.42f, h * 0.88f, w * 0.43f, h * 0.79f)
            close()
        }
        drawPath(tail, Color(0xFF08080B))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmerchApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("smerch_chat", 0) }
    val messages = remember {
        mutableStateListOf<ChatMessage>().apply {
            val raw = prefs.getString("messages", null)
            if (raw != null) runCatching {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val item = arr.getJSONObject(i)
                    add(ChatMessage(item.getString("text"), item.getBoolean("user")))
                }
            }
            if (isEmpty()) add(ChatMessage("Привет! Я Смерч. Это первая версия без подключённого ИИ, но чат уже работает. 🖤", false))
        }
    }
    var input by remember { mutableStateOf("") }
    var activeSection by remember { mutableStateOf("Чат") }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    fun saveMessages() {
        val arr = JSONArray()
        messages.forEach { arr.put(JSONObject().put("text", it.text).put("user", it.fromUser)) }
        prefs.edit().putString("messages", arr.toString()).apply()
    }
    fun sendMessage() {
        val value = input.trim()
        if (value.isNotEmpty()) {
            messages.add(ChatMessage(value, true))
            messages.add(ChatMessage("Я пока в демонстрационном режиме. Подключение ИИ появится в следующей версии.", false))
            input = ""
            saveMessages()
        }
    }
    fun newChat() {
        messages.clear()
        messages.add(ChatMessage("Новый чат создан. Привет! 🖤", false))
        saveMessages()
        activeSection = "Чат"
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Ink, surface = Panel, primary = Red,
        onBackground = Color.White, onSurface = Color.White
    )) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = true,
            drawerContent = {
                ModalDrawerSheet(
                    modifier = Modifier.fillMaxHeight().width(300.dp),
                    drawerContainerColor = Panel,
                    drawerContentColor = Color.White
                ) {
                    Column(Modifier.fillMaxWidth().padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SmerchMark(Modifier.size(54.dp))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("СМЕРЧ AI", fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                                Text("Меню приложения", color = Color.LightGray, fontSize = 12.sp)
                            }
                        }
                        Spacer(Modifier.height(20.dp))
                        HorizontalDivider(color = Color.DarkGray)
                        Spacer(Modifier.height(12.dp))
                        Text("ОСНОВНОЕ", color = Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        NavigationDrawerItem(
                            label = { Text("Чат") },
                            selected = activeSection == "Чат",
                            onClick = { activeSection = "Чат"; scope.launch { drawerState.close() } }
                        )
                        NavigationDrawerItem(
                            label = { Text("Новый чат") },
                            selected = false,
                            onClick = { newChat(); scope.launch { drawerState.close() } }
                        )
                        NavigationDrawerItem(
                            label = { Text("История чатов") },
                            selected = activeSection == "История чатов",
                            onClick = { activeSection = "История чатов"; scope.launch { drawerState.close() } }
                        )
                        Spacer(Modifier.height(12.dp))
                        Text("РАЗДЕЛЫ", color = Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        NavigationDrawerItem(
                            label = { Text("ИИ-помощники") },
                            selected = activeSection == "ИИ-помощники",
                            onClick = { activeSection = "ИИ-помощники"; scope.launch { drawerState.close() } }
                        )
                        NavigationDrawerItem(
                            label = { Text("Игры") },
                            selected = activeSection == "Игры",
                            onClick = { activeSection = "Игры"; scope.launch { drawerState.close() } }
                        )
                        NavigationDrawerItem(
                            label = { Text("Настройки") },
                            selected = activeSection == "Настройки",
                            onClick = { activeSection = "Настройки"; scope.launch { drawerState.close() } }
                        )
                        Spacer(Modifier.weight(1f))
                        Text("Smerch AI · первая версия", color = Color.Gray, fontSize = 11.sp)
                    }
                }
            }
        ) {
            Scaffold(
                containerColor = Ink,
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text("SMERCH AI", fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                                Text("Твой универсальный помощник", fontSize = 11.sp, color = Color.LightGray)
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(Icons.Default.Menu, contentDescription = "Открыть меню", tint = Color.White)
                            }
                        },
                        actions = {
                            IconButton(onClick = { newChat() }) {
                                Icon(Icons.Default.Add, contentDescription = "Новый чат", tint = Color.White)
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = Ink)
                    )
                },
                bottomBar = {
                    Row(
                        Modifier.fillMaxWidth().background(Panel).padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = input, onValueChange = { input = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("Напиши Смерчу…", color = Color.Gray) },
                            shape = RoundedCornerShape(24.dp), maxLines = 4,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Red, unfocusedBorderColor = Color.DarkGray,
                                focusedTextColor = Color.White, unfocusedTextColor = Color.White
                            )
                        )
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = { sendMessage() },
                            modifier = Modifier.size(48.dp).clip(CircleShape).background(Red)
                        ) {
                            Icon(Icons.Default.Send, contentDescription = "Отправить", tint = Color.White)
                        }
                    }
                }
            ) { padding ->
                Column(Modifier.fillMaxSize().padding(padding)) {
                    if (activeSection == "Чат") {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp),
                            contentPadding = PaddingValues(vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                Column(
                                    Modifier.fillMaxWidth().padding(vertical = 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    SmerchMark(Modifier.size(112.dp))
                                    Spacer(Modifier.height(10.dp))
                                    Text("Смерч", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                                    Text("На связи", color = Color(0xFFB4B4BC), fontSize = 12.sp)
                                }
                            }
                            items(messages) { message ->
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start
                                ) {
                                    Surface(
                                        color = if (message.fromUser) Color(0xFF632B32) else Panel,
                                        shape = RoundedCornerShape(18.dp),
                                        modifier = Modifier.widthIn(max = 300.dp)
                                    ) {
                                        Text(
                                            message.text,
                                            Modifier.padding(horizontal = 15.dp, vertical = 12.dp),
                                            color = Color.White, fontSize = 15.sp
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            "Первая версия · без ИИ · сообщения сохраняются на устройстве",
                            Modifier.fillMaxWidth().padding(bottom = 6.dp),
                            color = Color.Gray, fontSize = 10.sp
                        )
                    } else {
                        Column(
                            Modifier.fillMaxSize().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            SmerchMark(Modifier.size(88.dp))
                            Spacer(Modifier.height(16.dp))
                            Text(activeSection, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Этот раздел появится в следующих обновлениях.",
                                color = Color.LightGray
                            )
                            Spacer(Modifier.height(18.dp))
                            OutlinedButton(onClick = { activeSection = "Чат" }) {
                                Text("Вернуться в чат")
                            }
                        }
                    }
                }
            }
        }
    }
}
