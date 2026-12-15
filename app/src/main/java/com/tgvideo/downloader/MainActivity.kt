package com.tgvideo.downloader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { TGDownloaderScreen() }
    }
}

@Composable
fun TGDownloaderScreen() {
    val bg = Color(0xFF080D18)
    val panel = Color(0xFF121C2D)
    val cyan = Color(0xFF39D5F6)
    var query by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf("Chats") }
    MaterialTheme(colorScheme = darkColorScheme(
        primary = cyan, background = bg, surface = panel,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Column(Modifier.fillMaxSize().background(bg).padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFF123B58), modifier = Modifier.size(48.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.CloudDownload, null, tint = cyan, modifier = Modifier.size(28.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("TG Video Downloader", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("Your Telegram media library", color = Color(0xFF8FA5BC), fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(28.dp))
            Text("Your media, in one place.", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text("Connect Telegram to browse chats and videos.", color = Color(0xFF9BAEC3), modifier = Modifier.padding(top = 6.dp))
            Spacer(Modifier.height(22.dp))
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search chats or videos") },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = cyan) },
                singleLine = true, shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = cyan, unfocusedBorderColor = Color(0xFF29384D),
                    focusedTextColor = Color.White, unfocusedTextColor = Color.White
                )
            )
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("Chats", "Videos", "Downloads").forEach {
                    FilterChip(selected = tab == it, onClick = { tab = it }, label = { Text(it) })
                }
            }
            Spacer(Modifier.height(18.dp))
            Surface(color = panel, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp)) {
                    Text("Telegram connection", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                    Spacer(Modifier.height(8.dp))
                    Text("The Telegram sign-in and media browser are not connected yet. This starter screen is ready for the next integration step.", color = Color(0xFF9BAEC3), fontSize = 13.sp, lineHeight = 19.sp)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                        Text("Telegram connection coming next")
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Text("Only media you are allowed to save can be downloaded.", color = Color(0xFF71869D), fontSize = 11.sp)
        }
    }
}
