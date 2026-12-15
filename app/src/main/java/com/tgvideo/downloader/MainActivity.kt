package com.tgvideo.downloader

import android.os.Bundle
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import android.widget.VideoView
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
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import java.io.File
import java.text.DateFormat
import java.util.Date

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
    var apiHash by remember { mutableStateOf(CredentialVault.read(context).orEmpty()) }
    var controller by remember { mutableStateOf<TelegramController?>(null) }
    var accountMenuOpen by remember { mutableStateOf(false) }
    LaunchedEffect(apiHash) {
        if (controller == null && apiHash.isNotBlank()) {
            controller = runCatching { TelegramController(context, apiHash) }.getOrNull()
        }
    }
    var phone by remember { mutableStateOf("") }
    var phoneCode by remember { mutableStateOf("+880") }
    var code by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var emailCode by remember { mutableStateOf("") }
    var search by remember { mutableStateOf("") }
    var activeTab by remember { mutableStateOf("Chats") }
    var selectedChat by remember { mutableStateOf<TelegramChat?>(null) }
    val profileName = controller?.profileName?.collectAsState()?.value ?: "Telegram account"
    val profileAvatarPath = controller?.profileAvatarPath?.collectAsState()?.value

    val step = controller?.step?.collectAsState()?.value ?: AuthStep.CONFIG
    val status = controller?.status?.collectAsState()?.value ?: "Connect your Telegram account"
    val error = controller?.error?.collectAsState()?.value.orEmpty()
    val chats = controller?.chats?.collectAsState()?.value.orEmpty()
    val videos = controller?.videos?.collectAsState()?.value.orEmpty()
    val chatMessages = controller?.chatMessages?.collectAsState()?.value.orEmpty()
    val downloads = controller?.downloads?.collectAsState()?.value.orEmpty()
    val busy = controller?.busy?.collectAsState()?.value ?: false

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = TelegramBlue, onPrimary = Color.White, secondary = Color(0xFF35A7DE),
            background = Ink, surface = Panel, onBackground = TextPrimary, onSurface = TextPrimary,
            surfaceVariant = Panel2, onSurfaceVariant = Muted
        ),
        typography = MaterialTheme.typography.copy(
            bodyLarge = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.SansSerif, color = TextPrimary),
            bodyMedium = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.SansSerif, color = TextPrimary),
            bodySmall = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.SansSerif, color = Muted),
            titleLarge = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold),
            titleMedium = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold)
        )
    ) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0xFFEAF5FF), Color(0xFFF7FAFE), Color(0xFFEFF6FD)))
            )
        ) {
            if (controller == null && apiHash.isBlank()) {
                ApiSetupScreen(
                    apiHash = apiHash,
                    onHashChange = { apiHash = it },
                    onConnect = {
                        val value = apiHash.trim()
                        if (value.isNotBlank()) {
                            CredentialVault.write(context, value)
                            controller = runCatching { TelegramController(context, value) }.getOrElse {
                                Toast.makeText(context, it.message ?: "Could not start Telegram", Toast.LENGTH_LONG).show()
                                null
                            }
                        }
                    }
                )
            } else if (controller == null) {
                Column(Modifier.fillMaxSize().statusBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    CircularProgressIndicator(color = TelegramBlue)
                    Text("Restoring your Telegram session…", color = Muted, modifier = Modifier.padding(top = 14.dp))
                }
            } else if (step != AuthStep.READY) {
                AuthScreen(
                    step = step,
                    status = status,
                    error = error,
                    phone = phone,
                    phoneCode = phoneCode,
                    code = code,
                    password = password,
                    email = email,
                    emailCode = emailCode,
                    onPhoneChange = { phone = it },
                    onPhoneCodeChange = { phoneCode = it },
                    onCodeChange = { code = it },
                    onPasswordChange = { password = it },
                    onEmailChange = { email = it },
                    onEmailCodeChange = { emailCode = it },
                    onPhoneSubmit = { controller?.submitPhone(phoneCode + phone.filter { it.isDigit() }) },
                    onCodeSubmit = { controller?.submitCode(code) },
                    onPasswordSubmit = { controller?.submitPassword(password) },
                    onEmailSubmit = { controller?.submitEmail(email) },
                    onEmailCodeSubmit = { controller?.submitEmailCode(emailCode) },
                    busy = busy
                )
            } else {
                Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 18.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(48.dp).clip(CircleShape).background(Color(0xFFDCEFFA)), contentAlignment = Alignment.Center) {
                            if (!profileAvatarPath.isNullOrBlank()) {
                                AsyncImage(model = File(profileAvatarPath), contentDescription = "Telegram profile", modifier = Modifier.fillMaxSize().clip(CircleShape))
                            } else {
                                Icon(Icons.Default.Person, null, tint = TelegramBlue, modifier = Modifier.size(27.dp))
                            }
                        }
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(profileName, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Text("TG Video Downloader", fontSize = 11.sp, color = Muted)
                            Text(status, fontSize = 10.sp, color = Muted, maxLines = 1)
                        }
                        Box {
                            Surface(color = Color(0xFFE1F5EA), shape = CircleShape, modifier = Modifier.clickable { accountMenuOpen = true }) {
                                Text("CONNECTED  ▾", color = Color(0xFF16845B), fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp))
                            }
                            DropdownMenu(expanded = accountMenuOpen, onDismissRequest = { accountMenuOpen = false }) {
                                DropdownMenuItem(text = { Text("Log out") }, onClick = { accountMenuOpen = false; controller?.logout(); controller = null })
                            }
                        }
                    }

                    Spacer(Modifier.height(22.dp))
                    if (selectedChat != null && activeTab == "Chat") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = Panel2, shape = CircleShape, modifier = Modifier.clickable {
                                selectedChat = null
                                activeTab = "Chats"
                            }) {
                                Icon(Icons.Default.ArrowBack, "Back", modifier = Modifier.padding(9.dp), tint = TextPrimary)
                            }
                            Column(Modifier.padding(start = 10.dp).weight(1f)) {
                                Text(selectedChat!!.title, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, maxLines = 1)
                                Text("${chatMessages.size} messages loaded", color = Muted, fontSize = 11.sp)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                            item {
                                FilledTonalButton(onClick = { controller?.loadOlderChatMessages() }, modifier = Modifier.fillMaxWidth()) {
                                    Text("Load older messages")
                                }
                            }
                            items(chatMessages, key = { it.key }) { message ->
                                ChatMessageBubble(message, onPlay = { controller?.playChatMedia(message) })
                            }
                            if (chatMessages.isEmpty()) item { EmptyState("No messages found", "This chat may not have any messages available yet.") }
                        }
                    } else {
                        Text("Chats", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text("Your Telegram conversations and video library.", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 5.dp))
                        Spacer(Modifier.height(16.dp))
                        SearchField(search, { search = it }, "Search chats or downloads")
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Chats", "Downloads").forEach { tab ->
                                FilterChip(selected = activeTab == tab, onClick = { activeTab = tab; search = "" }, label = { Text(tab) })
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        if (activeTab == "Chats") {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.weight(1f)) {
                                val filtered = chats.filter { it.title.contains(search, true) || it.lastMessage.contains(search, true) }
                                items(filtered, key = { it.id }) { chat ->
                                    ChatCard(chat) {
                                        selectedChat = chat
                                        search = ""
                                        activeTab = "Chat"
                                        controller?.openChat(chat)
                                    }
                                }
                                item {
                                    FilledTonalButton(onClick = { controller?.loadMoreChats() }, modifier = Modifier.fillMaxWidth()) {
                                        Text("Load more chats")
                                    }
                                }
                                if (filtered.isEmpty()) item { EmptyState("No chats found", "Your accessible Telegram chats will appear here.") }
                            }
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                val filtered = downloads.filter { it.title.contains(search, true) || it.chatTitle.contains(search, true) }
                                items(filtered, key = { it.key }) { video ->
                                    VideoCard(video, onDownload = { controller?.download(video) }, onPause = { controller?.togglePause(video) }, onSave = {
                                        scope.launch {
                                            val uri = controller?.saveToGallery(video)
                                            Toast.makeText(context, if (uri != null) "Saved to gallery" else "File not ready", Toast.LENGTH_SHORT).show()
                                        }
                                    })
                                }
                                if (filtered.isEmpty()) item { EmptyState("No downloads yet", "Videos you download will appear here.") }
                            }
                        }
                    }
                    if (error.isNotBlank()) {
                        Text(error, color = Color(0xFFC33D48), fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                    }
                    Text("Protected Telegram content cannot be downloaded.", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 8.dp))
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
                        val countryCodeFocus = remember { FocusRequester() }
                        val numberFocus = remember { FocusRequester() }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box {
                                OutlinedTextField(
                                    value = phoneCode,
                                    onValueChange = { raw -> onPhoneCodeChange(raw.filter { it.isDigit() || it == '+' }.let { if (it.startsWith("+")) it else "+$it" }) },
                                    modifier = Modifier.width(116.dp).focusRequester(countryCodeFocus),
                                    leadingIcon = { Text(flagForCountry(countries.firstOrNull { it.second == phoneCode }?.first ?: "Bangladesh"), fontSize = 18.sp) },
                                    trailingIcon = { Icon(Icons.Default.ExpandMore, null, tint = Muted, modifier = Modifier.clickable { countryMenuOpen = true }) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { numberFocus.requestFocus() }),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                DropdownMenu(expanded = countryMenuOpen, onDismissRequest = { countryMenuOpen = false }) {
                                    countries.forEach { item ->
                                        DropdownMenuItem(
                                            text = { Text("${flagForCountry(item.first)}  ${item.first}  ${item.second}") },
                                            onClick = { onPhoneCodeChange(item.second); countryMenuOpen = false; numberFocus.requestFocus() }
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { onPhoneChange(it.filter { ch -> ch.isDigit() }) },
                                modifier = Modifier.weight(1f).focusRequester(numberFocus).onPreviewKeyEvent { event ->
                                    if (event.type == KeyEventType.KeyDown && event.key == Key.Backspace && phone.isEmpty()) {
                                        countryCodeFocus.requestFocus(); true
                                    } else false
                                },
                                label = { Text("Phone number") }, placeholder = { Text("1XXXXXXXXX") },
                                singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                shape = RoundedCornerShape(14.dp)
                            )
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
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (message.outgoing) Arrangement.End else Arrangement.Start) {
        Card(
            modifier = Modifier.fillMaxWidth(0.88f),
            shape = RoundedCornerShape(topStart = 17.dp, topEnd = 17.dp, bottomStart = if (message.outgoing) 17.dp else 5.dp, bottomEnd = if (message.outgoing) 5.dp else 17.dp),
            colors = CardDefaults.cardColors(containerColor = if (message.outgoing) Color(0xFFDDF3FF) else Color.White)
        ) {
            Column(Modifier.padding(10.dp)) {
                if (message.mediaKind == "video" || message.mediaKind == "photo") {
                    if (!message.localPath.isNullOrBlank()) {
                        if (message.mediaKind == "video") {
                            AndroidView(
                                factory = { ctx -> VideoView(ctx).apply {
                                    setVideoPath(message.localPath)
                                    setOnPreparedListener { player -> player.isLooping = false; start() }
                                } },
                                modifier = Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(12.dp)),
                                update = { view -> if (view.tag != message.localPath) { view.tag = message.localPath; view.setVideoPath(message.localPath); view.start() } }
                            )
                        } else {
                            AsyncImage(model = File(message.localPath), contentDescription = "Telegram photo", modifier = Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(12.dp)))
                        }
                    } else {
                        Box(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFE5EFF7)), contentAlignment = Alignment.Center) {
                            if (!message.thumbnailPath.isNullOrBlank()) AsyncImage(model = File(message.thumbnailPath), contentDescription = null, modifier = Modifier.fillMaxSize())
                            FilledTonalButton(onClick = onPlay, enabled = message.canSave) {
                                Icon(Icons.Default.Movie, null)
                                Text(if (message.canSave) "  Play" else "  Restricted")
                            }
                        }
                        if (message.mediaKind == "video") {
                            Text(message.mediaName.ifBlank { "Video" }, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, modifier = Modifier.padding(top = 7.dp))
                            Text(readableSize(message.mediaSize), color = Muted, fontSize = 10.sp)
                        }
                    }
                }
                if (message.text.isNotBlank()) Text(message.text, color = TextPrimary, fontSize = 14.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = if (message.mediaKind.isNotBlank()) 7.dp else 0.dp))
                Text(DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(message.date * 1000L)), color = Muted, fontSize = 9.sp, modifier = Modifier.align(Alignment.End).padding(top = 4.dp))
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
