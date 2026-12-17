package com.tgvideo.downloader

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import io.github.tdlibandroid.ktx.TdClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.drinkless.tdlib.TdApi
import java.io.File
import java.io.FileInputStream
import java.io.OutputStream

enum class AuthStep { CONFIG, PHONE, CODE, PASSWORD, EMAIL, EMAIL_CODE, READY, OTHER }

data class TelegramChat(
    val id: Long,
    val title: String,
    val lastMessage: String = "",
    val unreadCount: Int = 0,
    val protectedContent: Boolean = false,
    val avatarFileId: Int? = null,
    val avatarPath: String? = null,
    val lastMessageDate: Int = 0
)

data class TelegramChatMessage(
    val key: String,
    val messageId: Long,
    val date: Int,
    val outgoing: Boolean,
    val text: String,
    val mediaKind: String = "",
    val mediaFileId: Int? = null,
    val thumbnailPath: String? = null,
    val localPath: String? = null,
    val mediaName: String = "",
    val mediaSize: Long = 0,
    val canSave: Boolean = true
)

data class TelegramVideo(
    val key: String,
    val chatId: Long,
    val messageId: Long,
    val fileId: Int,
    val title: String,
    val chatTitle: String,
    val date: Int,
    val size: Long,
    val mimeType: String = "video/mp4",
    val thumbnailFileId: Int? = null,
    val thumbnailPath: String? = null,
    val localPath: String? = null,
    val progress: Int = 0,
    val downloaded: Boolean = false,
    val queued: Boolean = false,
    val paused: Boolean = false,
    val protectedContent: Boolean = false,
    val gallerySaved: Boolean = false
)

class TelegramController(
    private val context: Context,
    apiHash: String
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _step = MutableStateFlow(AuthStep.CONFIG)
    val step: StateFlow<AuthStep> = _step.asStateFlow()
    private val _status = MutableStateFlow("Connecting to Telegram…")
    val status: StateFlow<String> = _status.asStateFlow()
    private val _error = MutableStateFlow("")
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()
    val error: StateFlow<String> = _error.asStateFlow()
    private val _chats = MutableStateFlow<List<TelegramChat>>(emptyList())
    val chats: StateFlow<List<TelegramChat>> = _chats.asStateFlow()
    private val _chatMessages = MutableStateFlow<List<TelegramChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<TelegramChatMessage>> = _chatMessages.asStateFlow()
    private var oldestChatMessageId = 0L
    private var loadingChatHistory = false
    private var chatHistoryExhausted = false
    private val playbackFileMessages = mutableMapOf<Int, String>()
    private val _videos = MutableStateFlow<List<TelegramVideo>>(emptyList())
    val videos: StateFlow<List<TelegramVideo>> = _videos.asStateFlow()
    private val _downloads = MutableStateFlow<List<TelegramVideo>>(emptyList())
    val downloads: StateFlow<List<TelegramVideo>> = _downloads.asStateFlow()
    private val _profileName = MutableStateFlow("Telegram account")
    val profileName: StateFlow<String> = _profileName.asStateFlow()
    private val _profileAvatarPath = MutableStateFlow<String?>(null)
    val profileAvatarPath: StateFlow<String?> = _profileAvatarPath.asStateFlow()
    private val gallerySavedKeys = mutableSetOf<String>()
    private var profileAvatarFileId: Int? = null
    private val chatMap = LinkedHashMap<Long, TelegramChat>()
    private var activeChat: TelegramChat? = null
    private var oldestMessageId = 0L
    private var currentQuery = ""
    private var searchJob: Job? = null

    private val client: TdClient

    init {
        StartupTrace.mark(context, "before loading TDLib native library")
        System.loadLibrary("tdjni")
        StartupTrace.mark(context, "TDLib native library loaded")
        client = TdClient(
            filesDir = File(context.filesDir, "telegram-data").absolutePath,
            verbosityLevel = 1,
            apiId = TELEGRAM_API_ID,
            apiHash = apiHash
        )
        StartupTrace.mark(context, "TDLib client object created")
        scope.launch {
            client.updates.collect { update ->
                StartupTrace.mark(context, "received TDLib update: ${update.javaClass.simpleName}")
                handleUpdate(update)
            }
        }
        scope.launch {
            client.errors.collect { _error.value = it.message ?: "Telegram internal error" }
        }
        StartupTrace.mark(context, "before TDLib client.init")
        client.init()
        StartupTrace.mark(context, "TDLib client.init returned")
    }

    private suspend fun handleUpdate(update: TdApi.Update) {
        when (update) {
            is TdApi.UpdateAuthorizationState -> handleAuth(update.authorizationState)
            is TdApi.UpdateNewChat -> upsertChat(update.chat)
            is TdApi.UpdateChatTitle -> {
                val old = chatMap[update.chatId]
                if (old != null) {
                    chatMap[update.chatId] = old.copy(title = update.title)
                    publishChats()
                }
            }
            is TdApi.UpdateFile -> updateFile(update.file)
            is TdApi.UpdateFileDownload -> updateDownloadPause(update.fileId, update.isPaused)
            is TdApi.UpdateNewMessage -> {
                val chat = chatMap[update.message.chatId]
                if (chat != null && update.message.chatId == activeChat?.id) {
                    // New messages are loaded on demand from the chat history.
                }
            }
        }
    }

    private suspend fun handleAuth(state: TdApi.AuthorizationState) {
        StartupTrace.mark(context, "Telegram authorization state: ${state.javaClass.simpleName}")
        when (state) {
            is TdApi.AuthorizationStateWaitPhoneNumber -> {
                _step.value = AuthStep.PHONE
                _status.value = "Enter your Telegram phone number"
            }
            is TdApi.AuthorizationStateWaitCode -> {
                _step.value = AuthStep.CODE
                _status.value = "Enter the login code sent by Telegram"
            }
            is TdApi.AuthorizationStateWaitPassword -> {
                _step.value = AuthStep.PASSWORD
                _status.value = "Two-step verification password required"
            }
            is TdApi.AuthorizationStateReady -> {
                _step.value = AuthStep.READY
                _status.value = "Telegram connected"
                _error.value = ""
                runCatching {
                    val me = client.send(TdApi.GetMe())
                    _profileName.value = listOf(me.firstName, me.lastName).filter { it.isNotBlank() }.joinToString(" ").ifBlank { me.phoneNumber.takeIf { it.isNotBlank() } ?: "Telegram account" }
                    me.profilePhoto?.small?.id?.let { id ->
                        profileAvatarFileId = id
                        client.send(TdApi.DownloadFile(id, 16, 0, 0, false))
                    }
                }
                loadChats()
            }
            is TdApi.AuthorizationStateWaitOtherDeviceConfirmation -> {
                _step.value = AuthStep.OTHER
                _status.value = "Confirm the login from your Telegram app"
            }
            is TdApi.AuthorizationStateWaitEmailAddress -> {
                _step.value = AuthStep.EMAIL
                _status.value = "Enter the email address requested by Telegram"
            }
            is TdApi.AuthorizationStateWaitEmailCode -> {
                _step.value = AuthStep.EMAIL_CODE
                _status.value = "Enter the code sent to your email"
            }
            is TdApi.AuthorizationStateWaitRegistration -> {
                _step.value = AuthStep.OTHER
                _status.value = "This phone number is not registered. Create the account in the official Telegram app first."
            }
            is TdApi.AuthorizationStateLoggingOut -> _status.value = "Signing out…"
            is TdApi.AuthorizationStateClosing -> _status.value = "Closing Telegram session…"
            is TdApi.AuthorizationStateClosed -> _status.value = "Telegram session closed"
            else -> _status.value = "Preparing secure Telegram session…"
        }
    }

    private fun upsertChat(chat: TdApi.Chat) {
        val last = when (val content = chat.lastMessage?.content) {
            is TdApi.MessageText -> content.text.text
            is TdApi.MessageVideo -> "Video"
            is TdApi.MessagePhoto -> "Photo"
            is TdApi.MessageDocument -> content.document.fileName
            else -> ""
        }
        val old = chatMap[chat.id]
        val avatarId = chat.photo?.small?.id
        chatMap[chat.id] = TelegramChat(
            chat.id, chat.title, last, chat.unreadCount, chat.hasProtectedContent,
            avatarFileId = avatarId,
            avatarPath = old?.avatarPath,
            lastMessageDate = chat.lastMessage?.date ?: 0
        )
        if (avatarId != null && old?.avatarFileId != avatarId) {
            scope.launch { runCatching { client.send(TdApi.DownloadFile(avatarId, 16, 0, 0, false)) } }
        }
        publishChats()
    }

    private fun publishChats() {
        _chats.value = chatMap.values.sortedWith(compareByDescending<TelegramChat> { it.unreadCount > 0 }.thenByDescending { it.lastMessageDate })
    }

    fun submitPhone(phone: String) = scope.launch {
        _busy.value = true
        runCatching {
            client.send(TdApi.SetAuthenticationPhoneNumber(phone.trim(), null))
            _error.value = ""
        }.onFailure { _error.value = it.message ?: "Could not submit phone number" }
        _busy.value = false
    }

    fun submitCode(code: String) = scope.launch {
        _busy.value = true
        runCatching {
            client.send(TdApi.CheckAuthenticationCode(code.trim()))
            _error.value = ""
        }.onFailure { _error.value = it.message ?: "Invalid login code" }
        _busy.value = false
    }

    fun submitPassword(password: String) = scope.launch {
        _busy.value = true
        runCatching {
            client.send(TdApi.CheckAuthenticationPassword(password))
            _error.value = ""
        }.onFailure { _error.value = it.message ?: "Incorrect password" }
        _busy.value = false
    }

    fun submitEmail(email: String) = scope.launch {
        _busy.value = true
        runCatching {
            client.send(TdApi.SetAuthenticationEmailAddress(email.trim()))
            _error.value = ""
        }.onFailure { _error.value = it.message ?: "Could not submit email address" }
        _busy.value = false
    }

    fun submitEmailCode(code: String) = scope.launch {
        _busy.value = true
        runCatching {
            client.send(TdApi.CheckAuthenticationEmailCode(TdApi.EmailAddressAuthenticationCode(code.trim())))
            _error.value = ""
        }.onFailure { _error.value = it.message ?: "Incorrect email code" }
        _busy.value = false
    }

    fun logout() = scope.launch {
        runCatching { client.send(TdApi.LogOut()) }
            .onFailure { _error.value = it.message ?: "Could not log out" }
    }

    fun sendTextMessage(chatId: Long, rawText: String) = scope.launch {
        val text = rawText.trim()
        if (text.isEmpty()) return@launch
        runCatching {
            client.send(
                TdApi.SendMessage(
                    chatId, null, null, null, null,
                    TdApi.InputMessageText(TdApi.FormattedText(text, null), null, false)
                )
            )
            activeChat?.takeIf { it.id == chatId }?.let {
                oldestChatMessageId = 0L
                _chatMessages.value = emptyList()
                loadChatMessagePage()
            }
            _error.value = ""
        }.onFailure { _error.value = it.message ?: "Message could not be sent" }
    }

    fun loadChats() = scope.launch {
        runCatching {
            client.send(TdApi.LoadChats(TdApi.ChatListMain(), 100))
            client.send(TdApi.LoadChats(TdApi.ChatListArchive(), 100))
            val main = client.send(TdApi.GetChats(TdApi.ChatListMain(), 100))
            val archive = client.send(TdApi.GetChats(TdApi.ChatListArchive(), 100))
            (main.chatIds + archive.chatIds).distinct().forEach { id ->
                val chat = client.send(TdApi.GetChat(id))
                upsertChat(chat)
            }
            _status.value = "Loaded ${chatMap.size} Telegram chats"
        }.onFailure { _error.value = it.message ?: "Could not load chats" }
    }

    fun loadMoreChats() = scope.launch {
        runCatching {
            client.send(TdApi.LoadChats(TdApi.ChatListMain(), 100))
            client.send(TdApi.LoadChats(TdApi.ChatListArchive(), 100))
            val main = client.send(TdApi.GetChats(TdApi.ChatListMain(), 100))
            val archive = client.send(TdApi.GetChats(TdApi.ChatListArchive(), 100))
            (main.chatIds + archive.chatIds).distinct().forEach { id ->
                if (!chatMap.containsKey(id)) upsertChat(client.send(TdApi.GetChat(id)))
            }
            _status.value = "Loaded ${chatMap.size} chats"
        }.onFailure { _error.value = it.message ?: "Could not load more chats" }
    }

    fun openChat(chat: TelegramChat) {
        activeChat = chat
        oldestMessageId = 0
        _videos.value = emptyList()
        _chatMessages.value = emptyList()
        oldestChatMessageId = 0L
        loadingChatHistory = false
        chatHistoryExhausted = false
        loadChatMessages()
        loadOlderVideos()
    }

    fun loadChatMessages() = scope.launch { loadChatMessagePage() }

    fun loadOlderChatMessages() = scope.launch { loadChatMessagePage() }

    private suspend fun loadChatMessagePage() {
        val chat = activeChat ?: return
        if (loadingChatHistory || chatHistoryExhausted) return
        loadingChatHistory = true
        try {
        runCatching {
            val history = client.send(TdApi.GetChatHistory(chat.id, oldestChatMessageId, if (oldestChatMessageId == 0L) 0 else -1, 100, false))
            val page = history.messages.asList()
            if (page.isEmpty()) chatHistoryExhausted = true
            if (page.isNotEmpty()) oldestChatMessageId = page.minOf { it.id }
            val mapped = page.map { message ->
                var body = ""
                var kind = ""
                var fileId: Int? = null
                var thumbPath: String? = null
                var localPath: String? = null
                var name = ""
                var size = 0L
                when (val content = message.content) {
                    is TdApi.MessageText -> body = content.text.text
                    is TdApi.MessageVideo -> {
                        body = content.caption.text
                        kind = "video"; fileId = content.video.video.id
                        name = content.video.fileName.ifBlank { "Video" }
                        size = content.video.video.size.toLong()
                        thumbPath = content.video.thumbnail?.file?.local?.path?.takeIf { it.isNotBlank() }
                        localPath = content.video.video.local.path.takeIf { content.video.video.local.isDownloadingCompleted }
                    }
                    is TdApi.MessageDocument -> {
                        body = content.caption.text
                        kind = if (content.document.mimeType.startsWith("video/")) "video" else "file"
                        fileId = content.document.document.id
                        name = content.document.fileName.ifBlank { "File" }
                        size = content.document.document.size.toLong()
                        localPath = content.document.document.local.path.takeIf { content.document.document.local.isDownloadingCompleted }
                    }
                    is TdApi.MessagePhoto -> {
                        body = content.caption.text
                        kind = "photo"
                        val photo = content.photo.sizes.lastOrNull()?.photo
                        fileId = photo?.id
                        size = photo?.size?.toLong() ?: 0L
                        localPath = photo?.local?.path?.takeIf { photo.local.isDownloadingCompleted }
                    }
                    else -> {
                        // Keep service and less-common Telegram message types visible in history.
                        body = content.javaClass.simpleName
                            .removePrefix("Message")
                            .replace(Regex("([a-z])([A-Z])"), "$1 $2")
                            .ifBlank { "Telegram message" }
                    }
                }
                if (body.isBlank() && kind.isBlank()) {
                    body = "Telegram message"
                }
                TelegramChatMessage(
                    key = "${chat.id}:${message.id}", messageId = message.id, date = message.date,
                    outgoing = message.isOutgoing, text = body, mediaKind = kind, mediaFileId = fileId,
                    thumbnailPath = thumbPath, localPath = localPath, mediaName = name,
                    mediaSize = size, canSave = message.canBeSaved
                )
            }
            _chatMessages.value = (mapped + _chatMessages.value).distinctBy { it.key }.sortedBy { it.date }
            _status.value = "Loaded ${_chatMessages.value.size} messages"
        }.onFailure { _error.value = it.message ?: "Could not load chat messages" }
        } finally {
            loadingChatHistory = false
        }
    }

    fun playChatMedia(message: TelegramChatMessage) = scope.launch {
        val id = message.mediaFileId ?: return@launch
        // Viewing remains available in-app; protected media is never exported or added
        // to Downloads. TDLib performs the normal client-side media fetch.
        playbackFileMessages[id] = message.key
        runCatching {
            activeChat?.let { client.send(TdApi.OpenMessageContent(it.id, message.messageId)) }
            client.send(TdApi.DownloadFile(id, 32, 0, 0, false))
        }.onFailure { _error.value = it.message ?: "Could not load media for playback" }
    }

    fun loadOlderVideos() = scope.launch {
        val chat = activeChat ?: return@launch
        runCatching {
            val history = client.send(TdApi.GetChatHistory(chat.id, oldestMessageId, 0, 100, false))
            val page = history.messages.asList()
            val found = page.mapNotNull { videoFromMessage(chat, it) }
            val ids = page.map { it.id }
            if (ids.isNotEmpty()) oldestMessageId = ids.minOrNull() ?: oldestMessageId
            val merged = (_videos.value + found).distinctBy { it.key }
            _videos.value = merged.sortedByDescending { it.date }
            found.forEach { item ->
                item.thumbnailFileId?.let { id ->
                    scope.launch { runCatching { client.send(TdApi.DownloadFile(id, 16, 0, 0, false)) } }
                }
            }
            _status.value = if (found.isEmpty()) "No more videos found in ${chat.title}" else "Loaded ${found.size} more videos · ${_videos.value.size} total"
        }.onFailure { _error.value = it.message ?: "Could not search chat videos" }
    }

    private fun videoFromMessage(chat: TelegramChat, message: TdApi.Message): TelegramVideo? {
        val video = when (val content = message.content) {
            is TdApi.MessageVideo -> content.video
            is TdApi.MessageDocument -> {
                if (!content.document.mimeType.startsWith("video/")) return null
                return TelegramVideo(
                    "${chat.id}:${message.id}", chat.id, message.id,
                    content.document.document.id, content.document.fileName.ifBlank { "Telegram video" },
                    chat.title, message.date, content.document.document.size.toLong(),
                    mimeType = content.document.mimeType,
                    thumbnailFileId = content.document.thumbnail?.file?.id,
                    protectedContent = !message.canBeSaved
                )
            }
            else -> return null
        }
        val thumb = video.thumbnail?.file?.id
        return TelegramVideo(
            "${chat.id}:${message.id}", chat.id, message.id, video.video.id,
            video.fileName.ifBlank { "Telegram video" }, chat.title, message.date,
            video.video.size.toLong(), mimeType = video.mimeType, thumbnailFileId = thumb,
            protectedContent = !message.canBeSaved
        )
    }

    fun searchVideos(query: String) {
        currentQuery = query.trim()
        val chat = activeChat ?: return
        searchJob?.cancel()
        if (currentQuery.isBlank()) {
            oldestMessageId = 0
            loadOlderVideos()
            return
        }
        searchJob = scope.launch {
            delay(450)
            runCatching {
                val videoResults = client.send(
                    TdApi.SearchChatMessages(
                        chat.id, null, currentQuery, null, 0, 0, 100,
                        TdApi.SearchMessagesFilterVideo()
                    )
                )
                val documentResults = client.send(
                    TdApi.SearchChatMessages(
                        chat.id, null, currentQuery, null, 0, 0, 100,
                        TdApi.SearchMessagesFilterDocument()
                    )
                )
                _videos.value = (videoResults.messages.asList() + documentResults.messages.asList())
                    .distinctBy { it.id }
                    .mapNotNull { videoFromMessage(chat, it) }
                _videos.value.forEach { item ->
                    item.thumbnailFileId?.let { id ->
                        launch { runCatching { client.send(TdApi.DownloadFile(id, 16, 0, 0, false)) } }
                    }
                }
                _status.value = "Found ${_videos.value.size} matching videos"
            }.onFailure { _error.value = it.message ?: "Video search failed" }
        }
    }

    fun downloadBatch(items: List<TelegramVideo>) = scope.launch {
        val allowed = items.filter { !it.protectedContent && !it.downloaded }
        var started = 0
        allowed.forEach { video ->
            runCatching {
                client.send(TdApi.AddFileToDownloads(video.fileId, video.chatId, video.messageId, 32))
                upsertDownload(video.copy(progress = 0, queued = true, paused = false))
                started++
            }.onFailure { _error.value = it.message ?: "A video could not be queued" }
        }
        _status.value = "Added $started videos to the download queue"
    }

    fun download(video: TelegramVideo) = scope.launch {
        runCatching {
            check(!video.protectedContent) { "This chat has restricted saving. Telegram does not allow downloading this content." }
            client.send(TdApi.AddFileToDownloads(video.fileId, video.chatId, video.messageId, 32))
            upsertDownload(video.copy(progress = 0, queued = true, paused = false))
            _status.value = "Downloading ${video.title}"
        }.onFailure { _error.value = it.message ?: "Download could not start" }
    }

    fun togglePause(video: TelegramVideo) = scope.launch {
        runCatching {
            val nextPaused = !video.paused
            client.send(TdApi.ToggleDownloadIsPaused(video.fileId, nextPaused))
            val updated = video.copy(paused = nextPaused, queued = true)
            upsertDownload(updated)
            _videos.value = _videos.value.map { if (it.key == video.key) updated else it }
        }.onFailure { _error.value = it.message ?: "Could not change download state" }
    }

    private fun updateDownloadPause(fileId: Int, isPaused: Boolean) {
        _downloads.value = _downloads.value.map { if (it.fileId == fileId) it.copy(paused = isPaused, queued = true) else it }
        _videos.value = _videos.value.map { if (it.fileId == fileId) it.copy(paused = isPaused, queued = true) else it }
    }

    private fun updateFile(file: TdApi.File) {
        if (file.local.isDownloadingCompleted) {
            _chatMessages.value = _chatMessages.value.map { msg -> if (msg.mediaFileId == file.id) msg.copy(localPath = file.local.path) else msg }
            if (profileAvatarFileId == file.id) _profileAvatarPath.value = file.local.path
            chatMap.entries.forEach { entry ->
                if (entry.value.avatarFileId == file.id) {
                    entry.setValue(entry.value.copy(avatarPath = file.local.path))
                    publishChats()
                }
            }
            _videos.value = _videos.value.map { item ->
                if (item.thumbnailFileId == file.id) item.copy(thumbnailPath = file.local.path) else item
            }
        }
        val all = (_videos.value + _downloads.value).distinctBy { it.key }
        val matching = all.firstOrNull { it.fileId == file.id } ?: return
        val total = file.expectedSize.coerceAtLeast(file.local.downloadedSize)
        val percent = if (total > 0) ((file.local.downloadedSize * 100) / total).toInt().coerceIn(0, 100) else 0
        val updated = matching.copy(
            progress = percent,
            localPath = file.local.path.takeIf { it.isNotBlank() && file.local.isDownloadingCompleted },
            downloaded = file.local.isDownloadingCompleted,
            queued = !file.local.isDownloadingCompleted
        )
        upsertDownload(updated)
        _videos.value = _videos.value.map { if (it.key == updated.key) updated else it }
        if (updated.downloaded && updated.localPath != null && updated.key !in gallerySavedKeys) {
            gallerySavedKeys.add(updated.key)
            scope.launch {
                runCatching { saveToGallery(updated) }.onSuccess { uri ->
                    if (uri != null) {
                        val saved = updated.copy(gallerySaved = true)
                        upsertDownload(saved)
                        _videos.value = _videos.value.map { if (it.key == saved.key) saved else it }
                    } else {
                        gallerySavedKeys.remove(updated.key)
                        _error.value = "Downloaded, but automatic Gallery save failed."
                    }
                }.onFailure {
                    gallerySavedKeys.remove(updated.key)
                    _error.value = it.message ?: "Automatic Gallery save failed."
                }
            }
        }
    }

    private fun upsertDownload(item: TelegramVideo) {
        _downloads.value = (_downloads.value.filterNot { it.key == item.key } + item)
            .sortedByDescending { it.downloaded }.reversed()
    }

    suspend fun saveToGallery(video: TelegramVideo): Uri? = withContext(Dispatchers.IO) {
        val path = video.localPath ?: _downloads.value.firstOrNull { it.key == video.key }?.localPath
            ?: return@withContext null
        val source = File(path)
        if (!source.exists()) return@withContext null
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, safeName(video.title, video.mimeType))
            put(MediaStore.Video.Media.MIME_TYPE, video.mimeType.ifBlank { "video/mp4" })
            if (Build.VERSION.SDK_INT >= 29) {
                put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/TG Video Downloader")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            ?: return@withContext null
        try {
            resolver.openOutputStream(uri)?.use { output -> FileInputStream(source).use { it.copyTo(output) } }
            if (Build.VERSION.SDK_INT >= 29) {
                val done = ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }
                resolver.update(uri, done, null, null)
            }
            uri
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
    }

    private fun safeName(name: String, mimeType: String): String {
        val clean = name.replace(Regex("[^a-zA-Z0-9._ -]"), "_").trim()
        if (clean.contains('.') && clean.substringAfterLast('.').length in 2..5) return clean
        val extension = when (mimeType.lowercase()) {
            "video/webm" -> ".webm"
            "video/quicktime" -> ".mov"
            "video/x-matroska" -> ".mkv"
            "video/3gpp" -> ".3gp"
            else -> ".mp4"
        }
        return (clean.ifBlank { "telegram_video" }) + extension
    }

    fun visibleVideos(): List<TelegramVideo> {
        val q = currentQuery
        return if (q.isBlank()) _videos.value else _videos.value.filter {
            it.title.contains(q, true) || it.chatTitle.contains(q, true)
        }
    }

    companion object {
        const val TELEGRAM_API_ID = 34421344
    }
}
