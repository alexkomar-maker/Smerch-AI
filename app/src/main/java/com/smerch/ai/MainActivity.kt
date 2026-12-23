package com.smerch.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    var showMenu by remember { mutableStateOf(false) }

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

    MaterialTheme(colorScheme = darkColorScheme(
        background = Ink, surface = Panel, primary = Red,
        onBackground = Color.White, onSurface = Color.White
    )) {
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
                        IconButton(onClick = { showMenu = !showMenu }) {
                            Icon(Icons.Default.Menu, contentDescription = "Меню")
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            messages.clear()
                            messages.add(ChatMessage("Новый чат создан. Привет! 🖤", false))
                            saveMessages()
                        }) { Icon(Icons.Default.Add, contentDescription = "Новый чат") }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Ink)
                )
            },
            bottomBar = {
                Row(Modifier.fillMaxWidth().background(Panel).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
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
                    IconButton(onClick = { sendMessage() }, modifier = Modifier.size(48.dp).background(Red, CircleShape)) {
                        Icon(Icons.Default.Send, contentDescription = "Отправить", tint = Color.White)
                    }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                if (showMenu) {
                    Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                        colors = CardDefaults.cardColors(containerColor = Panel)) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Меню Смерча", fontWeight = FontWeight.Bold)
                            Text("История чатов и настройки появятся в следующих версиях.", color = Color.LightGray, fontSize = 13.sp)
                        }
                    }
                }
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp),
                    contentPadding = PaddingValues(vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Column(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(76.dp).background(Color(0xFF2A1015), CircleShape), contentAlignment = Alignment.Center) {
                                Text("◉", color = Red, fontSize = 42.sp, fontWeight = FontWeight.Black)
                            }
                            Spacer(Modifier.height(10.dp))
                            Text("Смерч", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Text("На связи", color = Color(0xFFB4B4BC), fontSize = 12.sp)
                        }
                    }
                    items(messages) { message ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start) {
                            Surface(
                                color = if (message.fromUser) Color(0xFF632B32) else Panel,
                                shape = RoundedCornerShape(18.dp), modifier = Modifier.widthIn(max = 300.dp)
                            ) {
                                Text(message.text, Modifier.padding(horizontal = 15.dp, vertical = 12.dp), color = Color.White, fontSize = 15.sp)
                            }
                        }
                    }
                }
                Text("Первая версия · без ИИ · сообщения сохраняются на устройстве",
                    Modifier.fillMaxWidth().padding(bottom = 6.dp), color = Color.Gray, fontSize = 10.sp)
            }
        }
    }
}
