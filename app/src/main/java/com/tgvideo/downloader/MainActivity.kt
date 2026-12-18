package com.tgvideo.downloader

import android.os.Bundle
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.FilterChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.compose.runtime.DisposableEffect
import java.io.File
import java.text.DateFormat
import java.util.Date

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        StartupTrace.begin(this)
        setContent { TGDownloaderApp() }
    }
}

private val Ink = Color(0xFFF4F8FE)
private val Panel = Color(0xFFFFFFFF)
private val Panel2 = Color(0xFFEAF2FC)
private val Cyan = Color(0xFF229ED9)
private val Muted = Color(0xFF718096)
private val TelegramBlue = Color(0xFF229ED9)
private val TextPrimary = Color(0xFF172B3A)
private val BorderSoft = Color(0xFFE2EAF3)

@Composable
fun TGDownloaderApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var apiHash by remember { mutableStateOf(CredentialVault.read(context) ?: "6966ea327688c4255dad92933112434c") }
    var controller by remember { mutableStateOf<TelegramController?>(null) }
    var startupError by remember { mutableStateOf("") }
    var startupAttempt by remember { mutableStateOf(0) }
    val previousStartupStage = remember { StartupTrace.previous(context) }
    var drawerOpen by remember { mutableStateOf(false) }
    var accountMenuOpen by remember { mutableStateOf(false) }
    var phone by remember { mutableStateOf("") }
    var phoneCode by remember { mutableStateOf("+880") }
    var code by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var emailCode by remember { mutableStateOf("") }
    var search by remember { mutableStateOf("") }
    var messageDraft by remember { mutableStateOf("") }
    var screen by remember { mutableStateOf("Chats") }
    var selectedChat by remember { mutableStateOf<TelegramChat?>(null) }
    var settingsPage by remember { mutableStateOf("Settings") }
    BackHandler(enabled = true) {
        when {
            drawerOpen -> drawerOpen = false
            screen == "Chat" -> { screen = "Chats"; selectedChat = null }
            screen == "Search" -> { screen = "Chats"; search = "" }
            screen == "SettingsPage" -> screen = "Settings"
            screen != "Chats" -> screen = "Chats"
            else -> { /* Keep the app on its home screen instead of exiting. */ }
        }
    }
    // Keep collectAsState calls unconditional and in a stable composition order.
    // Nullable safe-call chains around composable collectAsState() can corrupt slot reuse
    // when the controller changes from null to non-null during startup.
    val profileNameFlow = remember(controller) { controller?.profileName ?: MutableStateFlow("Telegram account") }
    val profileAvatarFlow = remember(controller) { controller?.profileAvatarPath ?: MutableStateFlow<String?>(null) }
    val profileName = profileNameFlow.collectAsState().value
    val profileAvatarPath = profileAvatarFlow.collectAsState().value
    LaunchedEffect(apiHash, startupAttempt) {
        if (apiHash.isNotBlank() && controller == null) {
            if (StartupTrace.isInterrupted(previousStartupStage) && startupAttempt == 0) {
                startupError = "The previous app process stopped during Telegram startup. Please share the checkpoint below."
                return@LaunchedEffect
            }
            startupError = ""
            runCatching {
                if (CredentialVault.read(context) != apiHash) CredentialVault.write(context, apiHash)
            }.onFailure {
                startupError = "Secure credential storage warning: ${it.message ?: it.javaClass.simpleName}"
            }
            StartupTrace.mark(context, "creating TelegramController")
            runCatching { TelegramController(context, apiHash) }
                .onSuccess {
                    controller = it
                    startupError = ""
                    StartupTrace.mark(context, "TelegramController created; waiting for Telegram authorization")
                }
                .onFailure {
                    startupError = "Telegram startup failed: ${it.message ?: it.javaClass.simpleName}"
                    StartupTrace.mark(context, "controller creation failed: ${it.javaClass.simpleName}")
                }
        }
    }
    val stepFlow = remember(controller) { controller?.step ?: MutableStateFlow(AuthStep.CONFIG) }
    val statusFlow = remember(controller) { controller?.status ?: MutableStateFlow("Connect your Telegram account") }
    val errorFlow = remember(controller) { controller?.error ?: MutableStateFlow("") }
    val chatsFlow = remember(controller) { controller?.chats ?: MutableStateFlow(emptyList<TelegramChat>()) }
    val messagesFlow = remember(controller) { controller?.chatMessages ?: MutableStateFlow(emptyList<TelegramChatMessage>()) }
    val step = stepFlow.collectAsState().value
    val status = statusFlow.collectAsState().value
    val error = errorFlow.collectAsState().value
    val chats = chatsFlow.collectAsState().value
    val chatMessages = messagesFlow.collectAsState().value
    val chatListState = rememberLazyListState()
    var initialChatScrollKey by remember { mutableStateOf("") }
    LaunchedEffect(screen, selectedChat?.id, chatMessages.size) {
        val chatKey = selectedChat?.id?.toString().orEmpty()
        if (screen == "Chat" && chatKey.isNotBlank() && chatMessages.isNotEmpty() && initialChatScrollKey != chatKey) {
            chatListState.scrollToItem(chatMessages.size)
            initialChatScrollKey = chatKey
        }
    }
    val downloadsFlow = remember(controller) { controller?.downloads ?: MutableStateFlow(emptyList<TelegramVideo>()) }
    val busyFlow = remember(controller) { controller?.busy ?: MutableStateFlow(false) }
    val downloads = downloadsFlow.collectAsState().value
    val busy = busyFlow.collectAsState().value

    MaterialTheme(
        colorScheme = lightColorScheme(primary = TelegramBlue, onPrimary = Color.White, secondary = Color(0xFF35A7DE),
            background = Ink, surface = Panel, onBackground = TextPrimary, onSurface = TextPrimary,
            surfaceVariant = Panel2, onSurfaceVariant = Muted),
        typography = MaterialTheme.typography.copy(
            bodyLarge = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.SansSerif, color = TextPrimary),
            bodyMedium = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.SansSerif, color = TextPrimary),
            bodySmall = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.SansSerif, color = Muted),
            titleLarge = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold),
            titleMedium = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold)
        )
    ) {
        Box(Modifier.fillMaxSize().background(Color(0xFFF4F7FA))) {
            when {
                controller == null && apiHash.isBlank() -> ApiSetupScreen(apiHash, { apiHash = it }) {
                    val value = apiHash.trim()
                    if (value.isNotBlank()) {
                        CredentialVault.write(context, value)
                        controller = runCatching { TelegramController(context, value) }.getOrElse {
                            Toast.makeText(context, it.message ?: "Could not start Telegram", Toast.LENGTH_LONG).show(); null
                        }
                    }
                }
                controller == null && startupError.isNotBlank() -> Column(
                    Modifier.fillMaxSize().statusBarsPadding().padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("Telegram could not start", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    Text(startupError, color = Muted, modifier = Modifier.padding(top = 12.dp))
                    Text("Last startup checkpoint: ${StartupTrace.read(context)}", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 10.dp))
                    Text("Previous process checkpoint: $previousStartupStage", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
                    Button(onClick = { shareStartupDiagnostics(context, startupError, previousStartupStage) }, modifier = Modifier.padding(top = 16.dp)) { Text("Share diagnostic details") }
                    Button(onClick = { StartupTrace.clear(context); startupAttempt++ }, modifier = Modifier.padding(top = 8.dp)) { Text("Retry") }
                }
                controller == null -> Column(
                    Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = TelegramBlue)
                    Text("Restoring your Telegram session…", color = Muted, modifier = Modifier.padding(top = 14.dp))
                    Text("Current checkpoint: ${StartupTrace.read(context)}", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 16.dp))
                    Text("Previous checkpoint: $previousStartupStage", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
                    Button(onClick = { shareStartupDiagnostics(context, "App is still restoring the Telegram session", previousStartupStage) }, modifier = Modifier.padding(top = 14.dp)) {
                        Text("Share diagnostic details")
                    }
                }
                step != AuthStep.READY -> AuthScreen(step, status, error, phone, phoneCode, code, password, email, emailCode,
                    { phone = it }, { phoneCode = it }, { code = it }, { password = it }, { email = it }, { emailCode = it },
                    { controller?.submitPhone(phoneCode + phone.filter { c -> c.isDigit() }) },
                    { controller?.submitCode(code) }, { controller?.submitPassword(password) },
                    { controller?.submitEmail(email) }, { controller?.submitEmailCode(emailCode) }, busy)
                else -> {
                    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                        if (screen == "Chat" && selectedChat != null) {
                            Row(Modifier.fillMaxWidth().background(Color.White).padding(start = 10.dp, end = 12.dp, top = 8.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("‹", color = TelegramBlue, fontSize = 32.sp, modifier = Modifier.clickable { screen = "Chats"; selectedChat = null }.padding(end = 15.dp))
                                Box(Modifier.size(42.dp).clip(CircleShape).background(Color(0xFFE6F2FA)), contentAlignment = Alignment.Center) {
                                    Text(selectedChat!!.title.take(1).uppercase(), color = TelegramBlue, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Column(Modifier.weight(1f).padding(start = 11.dp)) {
                                    Text(selectedChat!!.title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    Text(status, fontSize = 11.sp, color = Muted, maxLines = 1)
                                }
                                Text("⋮", fontSize = 24.sp, color = Muted, modifier = Modifier.clickable { drawerOpen = true }.padding(horizontal = 8.dp))
                            }
                            LazyColumn(state = chatListState, modifier = Modifier.weight(1f).fillMaxWidth().background(Color(0xFFE7EFF8)).padding(horizontal = 10.dp, vertical = 8.dp),
                                reverseLayout = false, verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                item {
                                    Text("LOAD OLDER MESSAGES", color = TelegramBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                                        modifier = Modifier.fillMaxWidth().clickable { controller?.loadOlderChatMessages() }.padding(12.dp))
                                }
                                items(chatMessages, key = { it.key }) { message ->
                                    ChatMessageBubble(message, onPlay = { controller?.playChatMedia(message) })
                                }
                                if (chatMessages.isEmpty()) item { EmptyState("No messages loaded", "This chat has no visible messages in the current history page.") }
                            }
                            Row(Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("＋", color = TelegramBlue, fontSize = 27.sp, modifier = Modifier.clickable {
                                    Toast.makeText(context, "Media attachments are being added next.", Toast.LENGTH_SHORT).show()
                                }.padding(horizontal = 8.dp))
                                OutlinedTextField(
                                    value = messageDraft,
                                    onValueChange = { messageDraft = it },
                                    modifier = Modifier.weight(1f),
                                    placeholder = { Text("Message", color = Muted) },
                                    maxLines = 4,
                                    shape = RoundedCornerShape(28.dp),
                                    singleLine = false
                                )
                                Text("➤", color = if (messageDraft.isBlank()) Muted else TelegramBlue, fontSize = 25.sp,
                                    modifier = Modifier.clickable(enabled = messageDraft.isNotBlank()) {
                                        controller?.sendTextMessage(selectedChat!!.id, messageDraft)
                                        messageDraft = ""
                                    }.padding(start = 12.dp, end = 5.dp))
                            }
                        } else {
                            Row(Modifier.fillMaxWidth().background(TelegramBlue).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("☰", color = Color.White, fontSize = 23.sp, modifier = Modifier.clickable { drawerOpen = true }.padding(end = 18.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(if (screen == "SettingsPage") settingsPage else screen, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                                    if (screen == "Chats") Text("Telegram", color = Color.White.copy(alpha = .8f), fontSize = 11.sp)
                                }
                                Text("⌕", color = Color.White, fontSize = 27.sp, modifier = Modifier.clickable { screen = "Search"; search = "" }.padding(horizontal = 10.dp))
                                Text("⋮", color = Color.White, fontSize = 24.sp, modifier = Modifier.clickable { accountMenuOpen = true })
                                DropdownMenu(expanded = accountMenuOpen, onDismissRequest = { accountMenuOpen = false }) {
                                    DropdownMenuItem(text = { Text("Profile") }, onClick = { accountMenuOpen = false; screen = "Profile" })
                                    DropdownMenuItem(text = { Text("Log out") }, onClick = { accountMenuOpen = false; controller?.logout(); controller = null })
                                }
                            }
                            when (screen) {
                                "Chats", "Archived Chats", "Search" -> {
                                    if (screen == "Search" || screen == "Chats") SearchField(search, { search = it }, "Search messages and people")
                                    if (screen == "Chats") Row(Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                                        Text("ALL CHATS", color = TelegramBlue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Text("PERSONAL", color = Muted, fontSize = 12.sp)
                                        Text("UNREAD", color = Muted, fontSize = 12.sp)
                                    }
                                    LazyColumn(Modifier.weight(1f).fillMaxWidth().background(Color.White)) {
                                        val filtered = chats.filter { it.title.contains(search, true) || it.lastMessage.contains(search, true) }
                                        items(filtered, key = { it.id }) { chat ->
                                            ChatCard(chat) { selectedChat = chat; initialChatScrollKey = ""; screen = "Chat"; search = ""; controller?.openChat(chat) }
                                        }
                                        item { Text("LOAD MORE CHATS", color = TelegramBlue, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                                            modifier = Modifier.fillMaxWidth().clickable { controller?.loadMoreChats() }.padding(18.dp)) }
                                        if (filtered.isEmpty()) item { EmptyState("No chats found", "Your real Telegram conversations will appear here after sync.") }
                                    }
                                }
                                "Downloads" -> LazyColumn(Modifier.weight(1f).fillMaxWidth().background(Color.White).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(downloads, key = { it.key }) { video ->
                                        VideoCard(video, onDownload = { controller?.download(video) }, onPause = { controller?.togglePause(video) }, onSave = {
                                            scope.launch {
                                                val uri = controller?.saveToGallery(video)
                                                Toast.makeText(context, if (uri != null) "Saved to gallery" else "File not ready", Toast.LENGTH_SHORT).show()
                                            }
                                        })
                                    }
                                    if (downloads.isEmpty()) item { EmptyState("No downloads yet", "Files you download from Telegram will appear here.") }
                                }
                                "Contacts", "Calls", "Saved Messages", "Profile" -> {
                                    val heading = when (screen) {
                                        "Contacts" -> "Your Telegram contacts"
                                        "Calls" -> "Recent Telegram calls"
                                        "Saved Messages" -> "Your saved messages"
                                        else -> profileName
                                    }
                                    Column(Modifier.weight(1f).fillMaxWidth().background(Color.White).verticalScroll(rememberScrollState()).padding(22.dp)) {
                                        if (screen == "Profile" && !profileAvatarPath.isNullOrBlank()) AsyncImage(model = File(profileAvatarPath), contentDescription = "Profile photo", modifier = Modifier.size(88.dp).clip(CircleShape))
                                        Text(heading, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                        Text(if (screen == "Profile") "Telegram account profile" else "This section will display live account data when its TDLib data source is connected.", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
                                        if (screen == "Profile") Text(status, color = TelegramBlue, fontSize = 12.sp, modifier = Modifier.padding(top = 16.dp))
                                        if (screen == "Contacts") Text("Contacts are not loaded by this build yet.", color = Muted, modifier = Modifier.padding(top = 20.dp))
                                        if (screen == "Calls") Text("Call history is not loaded by this build yet.", color = Muted, modifier = Modifier.padding(top = 20.dp))
                                        if (screen == "Saved Messages") Text("Open the Saved Messages chat in Telegram to see its real contents here.", color = Muted, modifier = Modifier.padding(top = 20.dp))
                                    }
                                }
                                "Settings", "SettingsPage" -> {
                                    LazyColumn(Modifier.weight(1f).fillMaxWidth().background(Color.White).padding(12.dp)) {
                                        item { Text(profileName, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(12.dp)) }
                                        item { Text("Telegram account · $status", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp)) }
                                        val options = listOf("Edit Profile", "Notifications and Sounds", "Privacy and Security", "Data and Storage", "Chat Settings", "Devices", "Language", "Appearance")
                                        items(options) { option ->
                                            Row(Modifier.fillMaxWidth().clickable { settingsPage = option; screen = "SettingsPage" }.padding(horizontal = 12.dp, vertical = 17.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Text(when(option) { "Edit Profile" -> "◉"; "Notifications and Sounds" -> "♬"; "Privacy and Security" -> "▣"; "Data and Storage" -> "⇩"; "Chat Settings" -> "▤"; "Devices" -> "▣"; "Language" -> "文"; else -> "◐" },
                                                    color = TelegramBlue, fontSize = 20.sp, modifier = Modifier.width(42.dp))
                                                Text(option, fontSize = 15.sp, modifier = Modifier.weight(1f))
                                                Text("›", color = Muted, fontSize = 22.sp)
                                            }
                                            Divider(color = BorderSoft)
                                        }
                                        if (screen == "SettingsPage") item {
                                            Text(settingsPage, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(12.dp))
                                            Text("This settings page is a UI entry point. Only options supported by the connected Telegram API will be made editable.", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                                        }
                                    }
                                }
                                else -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { EmptyState(screen, "This section is being prepared.") }
                            }
                            if (screen != "Chat") Row(Modifier.fillMaxWidth().background(Color.White).padding(vertical = 7.dp), horizontalArrangement = Arrangement.SpaceAround) {
                                listOf("Contacts", "Calls", "Chats", "Settings").forEach { item ->
                                    Column(Modifier.clickable { screen = item }.padding(horizontal = 8.dp, vertical = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(when(item) { "Contacts" -> "♙"; "Calls" -> "☎"; "Chats" -> "▤"; else -> "⚙" }, color = if (screen == item) TelegramBlue else Muted, fontSize = 20.sp)
                                        Text(item, color = if (screen == item) TelegramBlue else Muted, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                        if (error.isNotBlank()) Text(error, color = Color(0xFFC33D48), fontSize = 12.sp, modifier = Modifier.fillMaxWidth().background(Color.White).padding(8.dp))
                    }
                    if (drawerOpen) {
                        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .38f)).clickable { drawerOpen = false }) {
                            Column(Modifier.fillMaxHeight().fillMaxWidth(.82f).background(Color.White).clickable(enabled = false) {}.verticalScroll(rememberScrollState())) {
                                Box(Modifier.fillMaxWidth().background(TelegramBlue).padding(20.dp)) {
                                    Column {
                                        if (!profileAvatarPath.isNullOrBlank()) AsyncImage(model = File(profileAvatarPath), contentDescription = null, modifier = Modifier.size(58.dp).clip(CircleShape))
                                        else Box(Modifier.size(58.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) { Text("T", color = TelegramBlue, fontSize = 28.sp, fontWeight = FontWeight.Bold) }
                                        Text(profileName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.padding(top = 12.dp))
                                        Text(status, color = Color.White.copy(alpha = .8f), fontSize = 11.sp)
                                    }
                                }
                                listOf("New Group", "Contacts", "Calls", "People Nearby", "Saved Messages", "Archived Chats", "Downloads", "Settings", "Profile").forEach { item ->
                                    Row(Modifier.fillMaxWidth().clickable { drawerOpen = false; screen = item }.padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(when(item) { "New Group" -> "＋"; "Contacts" -> "♙"; "Calls" -> "☎"; "People Nearby" -> "⌖"; "Saved Messages" -> "▣"; "Archived Chats" -> "⌑"; "Downloads" -> "⇩"; "Settings" -> "⚙"; else -> "◉" },
                                            color = TelegramBlue, fontSize = 20.sp, modifier = Modifier.width(42.dp))
                                        Text(item, fontSize = 15.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ApiSetupScreen(apiHash: String, onHashChange: (String) -> Unit, onConnect: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.Center) {
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)) {
            Column(Modifier.padding(24.dp)) {
                Surface(color = Color(0xFFE5F4FC), shape = RoundedCornerShape(19.dp), modifier = Modifier.size(62.dp)) {
                    Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.CloudDownload, null, tint = TelegramBlue, modifier = Modifier.size(34.dp)) }
                }
                Spacer(Modifier.height(22.dp))
                Text("Connect Telegram", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text("Add your Telegram API hash once to securely connect your account.", color = Muted, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 8.dp, bottom = 22.dp))
                OutlinedTextField(value = apiHash, onValueChange = onHashChange, modifier = Modifier.fillMaxWidth(), label = { Text("Telegram API Hash") }, placeholder = { Text("Paste API hash from my.telegram.org") }, singleLine = true, shape = RoundedCornerShape(15.dp))
                Spacer(Modifier.height(16.dp))
                Button(onClick = onConnect, enabled = apiHash.trim().isNotEmpty(), modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Default.Lock, null, modifier = Modifier.size(17.dp))
                    Text("  Connect securely", modifier = Modifier.padding(vertical = 5.dp))
                }
                Text("Your API hash is encrypted with Android Keystore on this device. It is not sent to our server.", color = Muted, fontSize = 11.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 14.dp))
                Text("Get your API ID/hash from my.telegram.org. API ID is already configured.", color = Muted, fontSize = 11.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 7.dp))
            }
        }
    }
}

@Composable
private fun AuthScreen(
    step: AuthStep,
    status: String,
    error: String,
    phone: String,
    phoneCode: String,
    code: String,
    password: String,
    email: String,
    emailCode: String,
    onPhoneChange: (String) -> Unit,
    onPhoneCodeChange: (String) -> Unit,
    onCodeChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onEmailCodeChange: (String) -> Unit,
    onPhoneSubmit: () -> Unit,
    onCodeSubmit: () -> Unit,
    onPasswordSubmit: () -> Unit,
    onEmailSubmit: () -> Unit,
    onEmailCodeSubmit: () -> Unit,
    busy: Boolean
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var countryMenuOpen by remember { mutableStateOf(false) }
    val countries = listOf(
        "Bangladesh" to "+880", "United States" to "+1", "United Kingdom" to "+44", "India" to "+91",
        "Pakistan" to "+92", "Nepal" to "+977", "Sri Lanka" to "+94", "Malaysia" to "+60",
        "Saudi Arabia" to "+966", "United Arab Emirates" to "+971", "Qatar" to "+974", "Kuwait" to "+965",
        "Oman" to "+968", "Bahrain" to "+973", "Canada" to "+1", "Australia" to "+61",
        "New Zealand" to "+64", "Japan" to "+81", "South Korea" to "+82", "Singapore" to "+65",
        "Thailand" to "+66", "Indonesia" to "+62", "Philippines" to "+63", "Vietnam" to "+84",
        "China" to "+86", "Hong Kong" to "+852", "Germany" to "+49", "France" to "+33",
        "Italy" to "+39", "Spain" to "+34", "Netherlands" to "+31", "Sweden" to "+46",
        "Norway" to "+47", "Switzerland" to "+41", "Turkey" to "+90", "South Africa" to "+27",
        "Nigeria" to "+234", "Egypt" to "+20", "Brazil" to "+55", "Mexico" to "+52"
    )
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)) {
            Column(Modifier.padding(24.dp)) {
                Surface(color = Color(0xFFE5F4FC), shape = RoundedCornerShape(19.dp), modifier = Modifier.size(58.dp)) {
                    Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.CloudDownload, null, tint = TelegramBlue, modifier = Modifier.size(31.dp)) }
                }
                Spacer(Modifier.height(19.dp))
                Text("Welcome to Telegram", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text(status, color = Muted, fontSize = 13.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = 7.dp, bottom = 21.dp))
                when (step) {
                    AuthStep.PHONE -> {
                        val numberFocus = remember { FocusRequester() }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                modifier = Modifier.width(112.dp).height(56.dp).clickable { countryMenuOpen = true },
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFF3F8FC),
                                border = BorderStroke(1.dp, Color(0xFFB8D1E0))
                            ) {
                                Row(Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(flagForCountry(countries.firstOrNull { it.second == phoneCode }?.first ?: "Bangladesh"), fontSize = 19.sp)
                                    Text(phoneCode, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                    Icon(Icons.Default.ExpandMore, null, tint = Muted, modifier = Modifier.size(18.dp))
                                }
                            }
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { onPhoneChange(it.filter { ch -> ch.isDigit() }) },
                                modifier = Modifier.weight(1f).widthIn(min = 0.dp).focusRequester(numberFocus).onPreviewKeyEvent { event ->
                                    if (event.type == KeyEventType.KeyDown && event.key == Key.Backspace && phone.isEmpty()) {
                                        false
                                    } else false
                                },
                                label = { Text("Phone number") }, placeholder = { Text("1XXXXXXXXX") },
                                singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                shape = RoundedCornerShape(14.dp)
                            )
                        }
                        if (countryMenuOpen) {
                            Dialog(onDismissRequest = { countryMenuOpen = false }) {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(26.dp),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = .85f)),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xEFFFFFFF)),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 18.dp)
                                ) {
                                    Column(Modifier.padding(14.dp)) {
                                        Text("Choose country", fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(8.dp))
                                        LazyColumn(Modifier.heightIn(max = 480.dp)) {
                                            items(countries) { item ->
                                                Row(
                                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                                        .background(Brush.horizontalGradient(listOf(Color(0xDDF4FBFF), Color(0xDDE5F4FC))))
                                                        .clickable { onPhoneCodeChange(item.second); countryMenuOpen = false; numberFocus.requestFocus() }
                                                        .padding(horizontal = 12.dp, vertical = 13.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(flagForCountry(item.first), fontSize = 21.sp)
                                                    Text(item.first, modifier = Modifier.weight(1f).padding(start = 12.dp), fontSize = 14.sp)
                                                    Text(item.second, color = TelegramBlue, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(17.dp))
                        Button(onClick = onPhoneSubmit, enabled = !busy && phone.filter { it.isDigit() }.length >= 6 && phoneCode.startsWith("+"), modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp)) { if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White) else Icon(Icons.Default.Send, null); Text(if (busy) "  Please wait…" else "  Send login code", fontSize = 15.sp) }
                    }
                    AuthStep.CODE -> {
                        OutlinedTextField(code, onCodeChange, modifier = Modifier.fillMaxWidth(), label = { Text("Telegram login code") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(14.dp))
                        Spacer(Modifier.height(10.dp))
                        FilledTonalButton(onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val pasted = clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                            if (pasted.isNotBlank()) onCodeChange(pasted.filter { it.isDigit() })
                        }, modifier = Modifier.fillMaxWidth().height(46.dp), shape = RoundedCornerShape(13.dp)) { Icon(Icons.Default.ContentPaste, null); Text("  Paste code from clipboard") }
                        Spacer(Modifier.height(15.dp))
                        Button(onClick = onCodeSubmit, enabled = !busy && code.isNotBlank(), modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp)) { if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White) else Text("Verify code", fontSize = 15.sp) }
                    }
                    AuthStep.PASSWORD -> {
                        OutlinedTextField(password, onPasswordChange, modifier = Modifier.fillMaxWidth(), label = { Text("Two-step verification password") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), shape = RoundedCornerShape(14.dp))
                        Spacer(Modifier.height(15.dp))
                        Button(onClick = onPasswordSubmit, enabled = password.isNotBlank(), modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp)) { Text("Continue") }
                    }
                    AuthStep.EMAIL -> {
                        OutlinedTextField(email, onEmailChange, modifier = Modifier.fillMaxWidth(), label = { Text("Email address") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), shape = RoundedCornerShape(14.dp))
                        Spacer(Modifier.height(15.dp))
                        Button(onClick = onEmailSubmit, enabled = email.contains("@"), modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp)) { Text("Send email code") }
                    }
                    AuthStep.EMAIL_CODE -> {
                        OutlinedTextField(emailCode, onEmailCodeChange, modifier = Modifier.fillMaxWidth(), label = { Text("Email verification code") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(14.dp))
                        Spacer(Modifier.height(15.dp))
                        Button(onClick = onEmailCodeSubmit, enabled = emailCode.isNotBlank(), modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp)) { Text("Verify email code") }
                    }
                    else -> Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = TelegramBlue) }
                }
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 12.dp), color = TelegramBlue)
                if (error.isNotBlank()) Text(error, color = Color(0xFFC33D48), fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 12.dp))
                Text("Your Telegram login details are used only to connect this device.", color = Muted, fontSize = 11.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 17.dp))
            }
        }
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit, hint: String) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(hint, color = Muted) },
        leadingIcon = { Icon(Icons.Default.Search, null, tint = Cyan) },
        singleLine = true,
        shape = RoundedCornerShape(15.dp)
    )
}

@Composable
private fun ChatMessageBubble(message: TelegramChatMessage, onPlay: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.outgoing) Arrangement.End else Arrangement.Start
    ) {
        Card(
            modifier = Modifier.widthIn(max = 340.dp).wrapContentWidth(),
            shape = RoundedCornerShape(
                topStart = 18.dp, topEnd = 18.dp,
                bottomStart = if (message.outgoing) 18.dp else 5.dp,
                bottomEnd = if (message.outgoing) 5.dp else 18.dp
            ),
            colors = CardDefaults.cardColors(
                containerColor = if (message.outgoing) Color(0xFFDCEFFC) else Color.White
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(Modifier.padding(start = 10.dp, end = 10.dp, top = 9.dp, bottom = 6.dp)) {
                if (message.mediaKind == "video" || message.mediaKind == "photo") {
                    if (message.mediaKind == "video") {
                        if (!message.localPath.isNullOrBlank()) {
                            val playerContext = androidx.compose.ui.platform.LocalContext.current
                            val exoPlayer = remember(message.localPath) {
                                ExoPlayer.Builder(playerContext).build().apply {
                                    setMediaItem(MediaItem.fromUri(message.localPath!!))
                                    prepare()
                                    playWhenReady = false
                                }
                            }
                            DisposableEffect(exoPlayer) { onDispose { exoPlayer.release() } }
                            AndroidView(
                                factory = { ctx -> PlayerView(ctx).apply { player = exoPlayer; useController = true } },
                                update = { view -> view.player = exoPlayer },
                                modifier = Modifier.fillMaxWidth().widthIn(min = 250.dp, max = 320.dp)
                                    .height(184.dp).clip(RoundedCornerShape(12.dp))
                            )
                        } else {
                            Box(
                                Modifier.fillMaxWidth().widthIn(min = 250.dp, max = 320.dp)
                                    .height(184.dp).clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFDCEAF5)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!message.thumbnailPath.isNullOrBlank()) {
                                    AsyncImage(
                                        model = File(message.thumbnailPath),
                                        contentDescription = "Video thumbnail",
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Surface(
                                    color = Color(0xFFEBDDF7).copy(alpha = 0.96f),
                                    shape = RoundedCornerShape(28.dp),
                                    modifier = Modifier.clickable(onClick = onPlay)
                                ) {
                                    Row(
                                        Modifier.padding(horizontal = 22.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Movie, null, tint = Color(0xFF252331), modifier = Modifier.size(22.dp))
                                        Text("Play", color = Color(0xFF252331), fontSize = 16.sp, modifier = Modifier.padding(start = 10.dp))
                                    }
                                }
                            }
                        }
                        Text(
                            message.mediaName.ifBlank { "Video" },
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = TextPrimary,
                            modifier = Modifier.padding(top = 9.dp)
                        )
                        Text(readableSize(message.mediaSize), color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
                    } else {
                        val photoPath = message.localPath ?: message.thumbnailPath
                        if (!photoPath.isNullOrBlank()) {
                            AsyncImage(
                                model = File(photoPath),
                                contentDescription = "Telegram photo",
                                modifier = Modifier.fillMaxWidth().widthIn(min = 230.dp, max = 320.dp)
                                    .height(184.dp).clip(RoundedCornerShape(12.dp))
                            )
                        }
                    }
                }
                if (message.text.isNotBlank()) {
                    Text(
                        message.text,
                        color = TextPrimary,
                        fontSize = 16.sp,
                        lineHeight = 21.sp,
                        modifier = Modifier.padding(top = if (message.mediaKind.isNotBlank()) 7.dp else 0.dp)
                    )
                }
                Text(
                    DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(message.date * 1000L)),
                    color = Muted,
                    fontSize = 10.sp,
                    modifier = Modifier.align(Alignment.End).padding(top = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun ChatCard(chat: TelegramChat, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(containerColor = Panel)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp).clip(CircleShape).background(Color(0xFFE5F4FC)), contentAlignment = Alignment.Center) {
                if (!chat.avatarPath.isNullOrBlank()) {
                    AsyncImage(model = File(chat.avatarPath), contentDescription = chat.title, modifier = Modifier.fillMaxSize().clip(CircleShape))
                } else {
                    Text(chat.title.take(1).uppercase(), color = TelegramBlue, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(chat.title, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1)
                Text(chat.lastMessage.ifBlank { "Open chat video history" }, color = Muted, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(top = 3.dp))
            }
            if (chat.unreadCount > 0) {
                Surface(color = Color(0xFF1D6A67), shape = CircleShape) {
                    Text(chat.unreadCount.toString(), color = Color.White, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp))
                }
            }
        }
    }
}

@Composable
private fun VideoCard(video: TelegramVideo, onDownload: () -> Unit, onPause: () -> Unit, onSave: () -> Unit) {
    Card(shape = RoundedCornerShape(17.dp), colors = CardDefaults.cardColors(containerColor = Panel), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(88.dp, 66.dp).clip(RoundedCornerShape(11.dp)).background(Panel2),
                contentAlignment = Alignment.Center
            ) {
                if (!video.thumbnailPath.isNullOrBlank()) {
                    AsyncImage(model = File(video.thumbnailPath), contentDescription = null, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(Icons.Default.Movie, null, tint = Cyan, modifier = Modifier.size(29.dp))
                }
            }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(video.title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 2)
                Text(video.chatTitle, color = Muted, fontSize = 10.sp, maxLines = 1, modifier = Modifier.padding(top = 3.dp))
                Text(DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(video.date * 1000L)) + "  ·  " + readableSize(video.size), color = Muted, fontSize = 9.sp, modifier = Modifier.padding(top = 3.dp))
                if (video.queued && !video.downloaded) {
                    Text(if (video.paused) "Paused" else "Downloading ${video.progress}%", color = Cyan, fontSize = 10.sp, modifier = Modifier.padding(top = 4.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                    FilledTonalButton(onClick = onDownload, enabled = !video.downloaded && !video.queued && !video.protectedContent, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 9.dp, vertical = 0.dp)) {
                        Icon(Icons.Default.Download, null, modifier = Modifier.size(14.dp))
                        Text(when {
                            video.protectedContent -> "Protected"
                            video.downloaded -> "Ready"
                            video.queued -> "Queued"
                            else -> "Download"
                        }, fontSize = 10.sp, modifier = Modifier.padding(start = 4.dp))
                    }
                    if (video.queued && !video.downloaded) {
                        FilledTonalButton(onClick = onPause, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 9.dp, vertical = 0.dp)) {
                            Text(if (video.paused) "Resume" else "Pause", fontSize = 10.sp)
                        }
                    }
                    if (video.downloaded) {
                        FilledTonalButton(onClick = onSave, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 9.dp, vertical = 0.dp)) {
                            Icon(Icons.Default.FolderOpen, null, modifier = Modifier.size(14.dp))
                            Text(if (video.gallerySaved) "Saved" else "Save to gallery", fontSize = 10.sp, modifier = Modifier.padding(start = 4.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyState(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 34.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Default.Movie, null, tint = Color(0xFF55738C), modifier = Modifier.size(35.dp))
        Text(title, color = TextPrimary, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp))
        Text(subtitle, color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
    }
}

private fun shareStartupDiagnostics(context: Context, error: String, previousStage: String) {
    val version = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "unknown"
    }.getOrDefault("unknown")
    val report = listOf(
        "Telegram startup diagnostics",
        "App version: $version",
        "Device: ${Build.MANUFACTURER} ${Build.MODEL}",
        "Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})",
        "Previous process checkpoint: $previousStage",
        "Current checkpoint: ${StartupTrace.read(context)}",
        "Startup message: $error"
    ).joinToString("\n")
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Telegram app startup diagnostics")
        putExtra(Intent.EXTRA_TEXT, report)
    }
    context.startActivity(Intent.createChooser(send, "Share diagnostic details"))
}
private fun readableSize(bytes: Long): String {
    if (bytes <= 0) return "Size unknown"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024) String.format("%.1f GB", mb / 1024) else String.format("%.1f MB", mb)
}

private fun flagForCountry(name: String): String = when (name) {
    "Bangladesh" -> "🇧🇩"; "United States" -> "🇺🇸"; "United Kingdom" -> "🇬🇧"; "India" -> "🇮🇳"
    "Pakistan" -> "🇵🇰"; "Nepal" -> "🇳🇵"; "Sri Lanka" -> "🇱🇰"; "Malaysia" -> "🇲🇾"
    "Saudi Arabia" -> "🇸🇦"; "United Arab Emirates" -> "🇦🇪"; "Qatar" -> "🇶🇦"; "Kuwait" -> "🇰🇼"
    "Oman" -> "🇴🇲"; "Bahrain" -> "🇧🇭"; "Canada" -> "🇨🇦"; "Australia" -> "🇦🇺"
    "New Zealand" -> "🇳🇿"; "Japan" -> "🇯🇵"; "South Korea" -> "🇰🇷"; "Singapore" -> "🇸🇬"
    "Thailand" -> "🇹🇭"; "Indonesia" -> "🇮🇩"; "Philippines" -> "🇵🇭"; "Vietnam" -> "🇻🇳"
    "China" -> "🇨🇳"; "Hong Kong" -> "🇭🇰"; "Germany" -> "🇩🇪"; "France" -> "🇫🇷"
    "Italy" -> "🇮🇹"; "Spain" -> "🇪🇸"; "Netherlands" -> "🇳🇱"; "Sweden" -> "🇸🇪"
    "Norway" -> "🇳🇴"; "Switzerland" -> "🇨🇭"; "Turkey" -> "🇹🇷"; "South Africa" -> "🇿🇦"
    "Nigeria" -> "🇳🇬"; "Egypt" -> "🇪🇬"; "Brazil" -> "🇧🇷"; "Mexico" -> "🇲🇽"
    else -> "🌐"
}
