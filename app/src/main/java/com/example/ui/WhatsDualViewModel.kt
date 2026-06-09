package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.webkit.CookieManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.QuickReply
import com.example.data.SavedContact
import com.example.data.WhatsDualDatabase
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class WAAppTab {
    DUAL_WA,
    DIRECT_CHAT,
    WA_TOOLS,
    QUICK_TEMPLATES
}

class WhatsDualViewModel(private val database: WhatsDualDatabase) : ViewModel() {

    // Active screen navigation
    private val _currentTab = MutableStateFlow(WAAppTab.DUAL_WA)
    val currentTab: StateFlow<WAAppTab> = _currentTab.asStateFlow()

    // Active WebView Account Session (Session 1 vs Session 2)
    private val _activeSession = MutableStateFlow(1)
    val activeSession: StateFlow<Int> = _activeSession.asStateFlow()

    // Direct Chat Input States
    val directPhoneCode = MutableStateFlow("+62")
    val directPhoneNumber = MutableStateFlow("")
    val directMessage = MutableStateFlow("")

    // List of Direct Chat History
    private val _contactHistory = MutableStateFlow<List<SavedContact>>(emptyList())
    val contactHistory: StateFlow<List<SavedContact>> = _contactHistory.asStateFlow()

    // Text Repeater States
    val repeaterText = MutableStateFlow("")
    val repeaterCountStr = MutableStateFlow("10")
    val repeaterNewline = MutableStateFlow(true)
    private val _repeaterResult = MutableStateFlow("")
    val repeaterResult: StateFlow<String> = _repeaterResult.asStateFlow()

    // Fancy Font States
    val fontSourceText = MutableStateFlow("WhatsDual Ganda")
    private val _fancyFontsList = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val fancyFontsList: StateFlow<List<Pair<String, String>>> = _fancyFontsList.asStateFlow()

    // QR Code Generator States
    val qrInputText = MutableStateFlow("https://wa.me/62812345678")
    private val _generatedQrBitmap = MutableStateFlow<Bitmap?>(null)
    val generatedQrBitmap: StateFlow<Bitmap?> = _generatedQrBitmap.asStateFlow()

    // Room Database Quick Replies
    private val _quickReplies = MutableStateFlow<List<QuickReply>>(emptyList())
    val quickReplies: StateFlow<List<QuickReply>> = _quickReplies.asStateFlow()

    init {
        // Observe Contact History
        viewModelScope.launch {
            database.savedContactDao().getAllContacts().collect { list ->
                _contactHistory.value = list
            }
        }

        // Observe Quick Replies & Populate default Indonesian templates
        viewModelScope.launch {
            val initialList = database.quickReplyDao().getAllReplies().first()
            if (initialList.isEmpty()) {
                populateDefaultQuickReplies()
            }
            database.quickReplyDao().getAllReplies().collect { list ->
                _quickReplies.value = list
            }
        }

        // Generate initial QR and Fonts
        generateFonts(fontSourceText.value)
        generateQR(qrInputText.value)
    }

    fun selectTab(tab: WAAppTab) {
        _currentTab.value = tab
    }

    // Switch between Account 1 & Account 2 using the Cookie Swap mechanism
    fun switchSession(context: Context, targetSessionID: Int, onComplete: () -> Unit) {
        val currentSessionID = _activeSession.value
        if (currentSessionID == targetSessionID) return

        viewModelScope.launch {
            // 1. Save cookies of the session we are leaving
            saveSessionCookies(context, "session_${currentSessionID}_cookies")

            // 2. Clear current context webView cookies and restore target session cookies
            restoreSessionCookies(context, "session_${targetSessionID}_cookies")

            // 3. Mark the active session state
            _activeSession.value = targetSessionID
            onComplete()
        }
    }

    private fun saveSessionCookies(context: Context, sessionKey: String) {
        val cookieManager = CookieManager.getInstance()
        val cookieStr = cookieManager.getCookie("https://web.whatsapp.com") ?: ""
        val prefs = context.getSharedPreferences("whats_dual_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString(sessionKey, cookieStr).apply()
    }

    private fun restoreSessionCookies(context: Context, sessionKey: String) {
        val prefs = context.getSharedPreferences("whats_dual_prefs", Context.MODE_PRIVATE)
        val cookieStr = prefs.getString(sessionKey, "") ?: ""
        val cookieManager = CookieManager.getInstance()
        cookieManager.removeAllCookies(null)

        if (cookieStr.isNotEmpty()) {
            val cookies = cookieStr.split(";")
            for (cookie in cookies) {
                val trimmed = cookie.trim()
                if (trimmed.isNotEmpty()) {
                    cookieManager.setCookie("https://web.whatsapp.com", trimmed)
                }
            }
        }
        cookieManager.flush()
    }

    fun forceResetSession(context: Context, sessionID: Int, onComplete: () -> Unit) {
        val prefs = context.getSharedPreferences("whats_dual_prefs", Context.MODE_PRIVATE)
        prefs.edit().remove("session_${sessionID}_cookies").apply()
        
        if (_activeSession.value == sessionID) {
            val cookieManager = CookieManager.getInstance()
            cookieManager.removeAllCookies(null)
            cookieManager.flush()
        }
        onComplete()
    }

    // Direct Chat Contacts Persistence
    fun logDirectChat(phoneNumber: String, name: String = "") {
        viewModelScope.launch {
            val formattedName = if (name.trim().isEmpty()) "Chat di $phoneNumber" else name.trim()
            database.savedContactDao().insertContact(
                SavedContact(
                    phoneNumber = phoneNumber,
                    contactName = formattedName,
                    timestamp = System.currentTimeMillis()
                )
            )
        }
    }

    fun deleteContact(contact: SavedContact) {
        viewModelScope.launch {
            database.savedContactDao().deleteContact(contact)
        }
    }

    // Text Repeater Engine
    fun runRepeater() {
        val count = repeaterCountStr.value.toIntOrNull() ?: 1
        val rawText = repeaterText.value
        if (rawText.isEmpty()) {
            _repeaterResult.value = ""
            return
        }
        val sb = StringBuilder()
        val separator = if (repeaterNewline.value) "\n" else " "
        for (i in 1..count.coerceIn(1, 10000)) {
            sb.append(rawText)
            if (i < count) {
                sb.append(separator)
            }
        }
        _repeaterResult.value = sb.toString()
    }

    // Fancy Font Generator
    fun generateFonts(text: String) {
        if (text.isEmpty()) {
            _fancyFontsList.value = emptyList()
            return
        }
        
        // Unicode character maps for fonts
        val bubbleMap = "ⓐⓑⓒⓓⓔⓕⓖⓗⓘⓙⓚⓛⓜⓝⓞⓟⓠⓡⓢⓣⓤⓥⓦⓧⓨⓩ"
        val bubbleMapCaps = "ⒶⒷⒸⒹⒺⒻⒼⒽⒾⒿⓀⓁⓂⓃⓄⓅⓆⓇⓈⓉⓊⓋⓌⓍⓎⓏ"
        
        val gothicMap = "𝔞𝔟𝔠𝔡𝔢𝔣𝔤𝔥𝔦𝔧𝔨𝔩𝔪𝔫𝔬𝔭𝔮𝔯𝔰𝔱𝔲𝔳𝔴𝔵𝔶𝔷"
        val gothicMapCaps = "𝔄𝔅𝔄𝔇𝔈𝔉𝔊ℌ𝔍𝔍𝔎𝔏𝔐𝔑𝔒𝔓𝔔ℜ𝔖𝔗𝔘𝔙𝔚𝔛𝔜ℨ"
        
        val monoMap = "𝚠𝚑𝚊𝚝𝚜𝚍𝚞𝚊𝚕𝚎𝚏𝚐𝚑𝚒𝚓𝚔𝚕𝚖𝚗𝚘𝚙𝚚𝚛𝚜𝚝𝚞𝚟𝚠𝚡𝚢𝚣" // simplified monospace list
        val smallCapsMap = "ᴀʙᴄᴅᴇғɢʜɪᴊᴋʟᴍɴᴏᴘǫʀsᴛᴜᴠᴡxʏᴢ"

        val styles = listOf(
            Pair("Gelembung / Bubble", applyCustomFontMap(text, "abcdefghijklmnopqrstuvwxyz", bubbleMap, "ABCDEFGHIJKLMNOPQRSTUVWXYZ", bubbleMapCaps)),
            Pair("Gothic / Fraktur", applyCustomFontMap(text, "abcdefghijklmnopqrstuvwxyz", gothicMap, "ABCDEFGHIJKLMNOPQRSTUVWXYZ", gothicMapCaps)),
            Pair("Huruf Kecil / Small Caps", applyCustomFontMap(text, "abcdefghijklmnopqrstuvwxyz", smallCapsMap, "ABCDEFGHIJKLMNOPQRSTUVWXYZ", smallCapsMap)),
            Pair("Tebal / Bold Hack", "Bold Style: **$text**"),
            Pair("Coret / Strikethrough", text.map { "$it\u0336" }.joinToString("")),
            Pair("Garis Bawah / Underline", text.map { "$it\u0332" }.joinToString("")),
            Pair("Terbalik / Upside Down", flipText(text)),
            Pair("Sandi / Cyber Spacer", text.map { "$it " }.joinToString("")),
            Pair("Gaya Braket", text.map { "[$it]" }.joinToString("")),
            Pair("Estetik Spark", "✨ $text ✨")
        )
        _fancyFontsList.value = styles
    }

    private fun applyCustomFontMap(
        input: String,
        srcLower: String,
        destLower: String,
        srcUpper: String,
        destUpper: String
    ): String {
        return input.map { char ->
            val idxLower = srcLower.indexOf(char)
            if (idxLower != -1 && idxLower < destLower.length) {
                destLower[idxLower]
            } else {
                val idxUpper = srcUpper.indexOf(char)
                if (idxUpper != -1 && idxUpper < destUpper.length) {
                    destUpper[idxUpper]
                } else {
                    char
                }
            }
        }.joinToString("")
    }

    private fun flipText(input: String): String {
        val normal = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ1234567890,.?!'\"()<>"
        val flipped = "zʎxʍʌnʇsɹbdouɯlʞɾıɥƃɟǝpɔqɐZ⅄XMΛ∩┴SɹBdONW┴ʞſIHפℲƎDƆB∀ƖᄅƐㄣϛ9ㄥ860''¿¡,⅁()><"
        val sb = StringBuilder()
        for (i in input.length - 1 downTo 0) {
            val char = input[i]
            val idx = normal.indexOf(char)
            if (idx != -1 && idx < flipped.length) {
                sb.append(flipped[idx])
            } else {
                sb.append(char)
            }
        }
        return sb.toString()
    }

    // QR Code Local Gen
    fun generateQR(text: String) {
        if (text.isEmpty()) {
            _generatedQrBitmap.value = null
            return
        }
        viewModelScope.launch {
            _generatedQrBitmap.value = makeQR(text)
        }
    }

    private fun makeQR(content: String, size: Int = 400): Bitmap? {
        return try {
            val writer = QRCodeWriter()
            val bitMatrix = writer.encode(content, BarcodeFormat.QR_CODE, size, size)
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            for (x in 0 until size) {
                for (y in 0 until size) {
                    bitmap.setPixel(x, y, if (bitMatrix[x, y]) AndroidColor.BLACK else AndroidColor.WHITE)
                }
            }
            bitmap
        } catch (e: Exception) {
            null
        }
    }

    // Quick Reply Rooms persistence
    fun addQuickReply(title: String, content: String, category: String) {
        viewModelScope.launch {
            val reply = QuickReply(title = title, content = content, category = category)
            database.quickReplyDao().insertReply(reply)
            // Trigger refresh
            _quickReplies.value = database.quickReplyDao().getAllReplies().first()
        }
    }

    fun deleteQuickReply(reply: QuickReply) {
        viewModelScope.launch {
            database.quickReplyDao().deleteReply(reply)
            _quickReplies.value = database.quickReplyDao().getAllReplies().first()
        }
    }

    private suspend fun populateDefaultQuickReplies() {
        val defaults = listOf(
            QuickReply(title = "Salam Pembuka Sapaan", content = "Halo! Terima kasih telah menghubungi kami. Ada yang bisa dibantu?", category = "Umum"),
            QuickReply(title = "Format Pemesanan Toko", content = "Silakan isi format order berikut:\nNama:\nHP:\nAlamat Lengkap:\nDaftar Pesanan:\nMetode Pembayaran:", category = "Format Toko"),
            QuickReply(title = "Sedang Sibuk", content = "Halo, maaf saat ini saya sedang sibuk dan berada di jalan. Saya akan membalas pesan Anda segera setelah sampai.", category = "Personal / Sibuk"),
            QuickReply(title = "Konfirmasi Pembayaran", content = "Terima kasih! Pembayaran Anda telah kami verifikasi. Pesanan Anda diproses untuk pengiriman hari ini.", category = "Transaksi"),
            QuickReply(title = "Nomor Rekening Toko", content = "Silakan transfer ke rekening berikut:\nBank BCA: 123-456-7890 (a/n WhatsDual Store)\nBank Mandiri: 987-654-3210", category = "Transaksi"),
            QuickReply(title = "Ucapan Terima Kasih", content = "Terima kasih banyak telah berbelanja di tempat kami! Semoga harimu menyenangkan! 🙏☕", category = "Umum")
        )
        for (reply in defaults) {
            database.quickReplyDao().insertReply(reply)
        }
        _quickReplies.value = database.quickReplyDao().getAllReplies().first()
    }
}

class WhatsDualViewModelFactory(private val database: WhatsDualDatabase) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(WhatsDualViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return WhatsDualViewModel(database) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
