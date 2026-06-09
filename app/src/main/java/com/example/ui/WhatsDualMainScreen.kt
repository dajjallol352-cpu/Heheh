package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.QuickReply
import com.example.data.SavedContact
import com.example.ui.theme.*
import kotlinx.coroutines.launch

// --- Glassmorphic Containers ---
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = modifier
            .background(
                color = Color(0x1AFFFFFF),
                shape = RoundedCornerShape(cornerRadius)
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0x4DFFFFFF),
                        Color(0x0DFFFFFF)
                    )
                ),
                shape = RoundedCornerShape(cornerRadius)
            )
            .clip(RoundedCornerShape(cornerRadius))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

// --- Claymorphic Containers & Buttons ---
@Composable
fun ClayCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = ClayCyanLight,
    cornerRadius: Dp = 24.dp,
    elevation: Dp = 6.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = RoundedCornerShape(cornerRadius),
                clip = false
            )
            .border(
                width = 2.dp,
                color = Color.White.copy(alpha = 0.9f),
                shape = RoundedCornerShape(cornerRadius)
            ),
        color = backgroundColor,
        shape = RoundedCornerShape(cornerRadius)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun ClayButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = CyberEmerald,
    textColor: Color = SpaceDarkBgStart,
    text: String,
    icon: ImageVector? = null,
    testTag: String = ""
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    
    // Smooth 3D click offset compression
    val scaleOffset by animateDpAsState(
        targetValue = if (isPressed) 3.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium)
    )

    Box(
        modifier = modifier
            .offset(y = scaleOffset)
            .shadow(
                elevation = if (isPressed) 2.dp else 6.dp,
                shape = RoundedCornerShape(20.dp),
                clip = false
            )
            .background(backgroundColor, RoundedCornerShape(20.dp))
            .border(
                width = 2.dp,
                color = Color.White.copy(alpha = 0.5f),
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .testTag(testTag)
            .padding(vertical = 14.dp, horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                color = textColor,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.SansSerif
            )
        }
    }
}

// Simple floating clay-puffed toggle buttons
@Composable
fun ClayToggleSessionBtn(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isSelected) CyberEmerald else Color.White.copy(alpha = 0.15f)
    val txtColor = if (isSelected) SpaceDarkBgStart else Color.White
    val borderWeight = if (isSelected) 2.dp else 1.dp
    val borderColor = if (isSelected) Color.White else Color.White.copy(alpha = 0.2f)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(borderWeight, borderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = txtColor,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp
        )
    }
}

// Master Layout Screen with moving fluid blob elements on backing background
@Composable
fun WhatsDualMainScreen(viewModel: WhatsDualViewModel) {
    val context = LocalContext.current
    val currentTab by viewModel.currentTab.collectAsState()
    
    // Backdrop animated gradient state variables to render continuous fluid blobs
    val infiniteTransition = rememberInfiniteTransition(label = "BG Blob")
    val blobOffset1 by infiniteTransition.animateFloat(
        initialValue = -100f,
        targetValue = 100f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Blob1"
    )
    val blobOffset2 by infiniteTransition.animateFloat(
        initialValue = 150f,
        targetValue = -150f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Blob2"
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            // High-glass frosted material custom BottomNavigation
            WhatsDualBottomNav(
                currentTab = currentTab,
                onTabSelect = { viewModel.selectTab(it) }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .drawBehind {
                    // Backing radial fluid decorations for Glassmorphism
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(SpaceDarkBgStart, SpaceDarkBgEnd)
                        )
                    )
                    // Draw neon green and blue cyber background clouds
                    drawCircle(
                        color = WhatsAppTeal.copy(alpha = 0.35f),
                        radius = 450f,
                        center = center.copy(
                            x = center.x + blobOffset1,
                            y = center.y + blobOffset2
                        )
                    )
                    drawCircle(
                        color = CyberCyan.copy(alpha = 0.25f),
                        radius = 400f,
                        center = center.copy(
                            x = center.x + blobOffset2,
                            y = center.y - blobOffset1
                        )
                    )
                }
        ) {
            // App Name static header bar (Glowy Glass)
            Column(modifier = Modifier.fillMaxSize()) {
                WhatsDualHeader()
                
                // Content display switching
                Box(modifier = Modifier.weight(1f)) {
                    AnimatedContent(
                        targetState = currentTab,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(220)) togetherWith 
                            fadeOut(animationSpec = tween(220))
                        },
                        label = "tab_switching"
                    ) { tab ->
                        when (tab) {
                            WAAppTab.DUAL_WA -> DualWebviewTab(viewModel)
                            WAAppTab.DIRECT_CHAT -> DirectChatTab(viewModel)
                            WAAppTab.WA_TOOLS -> WaToolsTab(viewModel)
                            WAAppTab.QUICK_TEMPLATES -> QuickTemplatesTab(viewModel)
                        }
                    }
                }
            }
        }
    }
}

// Glowing Header Bar
@Composable
fun WhatsDualHeader() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0x26000000))
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(Color(0x33FFFFFF), Color.Transparent)
                ),
                shape = androidx.compose.ui.graphics.RectangleShape
            )
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Text(
                    text = "WHATSDUAL",
                    color = CyberEmerald,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp,
                    fontFamily = FontFamily.SansSerif
                )
                Text(
                    text = "Dual Account & Utility Hub",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            
            // Neon status dot indicating dynamic clay bubble
            Box(
                modifier = Modifier
                    .shadow(4.dp, CircleShape)
                    .background(Color.White.copy(alpha = 0.1f), CircleShape)
                    .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                    .padding(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(CyberEmerald, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ONLINE",
                        color = CyberEmerald,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// --------------------- TABS IMPLEMENTATIONS ---------------------

// TAB 1: Whatsapp Dual Webview (The core functional model)
@Composable
fun DualWebviewTab(viewModel: WhatsDualViewModel) {
    val context = LocalContext.current
    val activeSession by viewModel.activeSession.collectAsState()
    var triggerReload by remember { mutableStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Frosted Control Bar for active sessions selection
        GlassCard(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ClayToggleSessionBtn(
                        text = "🟢 Akun Ganda 1",
                        isSelected = activeSession == 1,
                        onClick = {
                            viewModel.switchSession(context, 1) {
                                triggerReload++
                            }
                        }
                    )
                    ClayToggleSessionBtn(
                        text = "🔵 Akun Ganda 2",
                        isSelected = activeSession == 2,
                        onClick = {
                            viewModel.switchSession(context, 2) {
                                triggerReload++
                            }
                        }
                    )
                }

                // Quick buttons for active session reload and cookies clear
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = { triggerReload++ },
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.1f), CircleShape)
                            .size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Muat Ulang WA Web",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            viewModel.forceResetSession(context, activeSession) {
                                Toast.makeText(context, "Akun $activeSession Berhasil Direset", Toast.LENGTH_SHORT).show()
                                triggerReload++
                            }
                        },
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.1f), CircleShape)
                            .size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Logout,
                            contentDescription = "Keluar Adon",
                            tint = ClayPink,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = CyberCyan,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Gunakan browser deskop untuk scan QR Code di akun ${activeSession}.",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // WebView display viewport
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .padding(bottom = 12.dp)
                .background(Color.Black, RoundedCornerShape(20.dp))
                .border(2.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
        ) {
            // Displaying actual modular Webview engine
            key(activeSession, triggerReload) {
                WhatsAppWebEngine(
                    sessionID = activeSession,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
fun WhatsAppWebEngine(sessionID: Int, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var showLoading by remember { mutableStateOf(true) }

    Box(modifier = modifier) {
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = android.view.ViewGroup.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    
                    // Critical Desktop user agent so that WA web registers it correctly
                    val desktopUserAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
                    
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        databaseEnabled = true
                        useWideViewPort = true
                        loadWithOverviewMode = true
                        setSupportZoom(true)
                        builtInZoomControls = true
                        displayZoomControls = false
                        userAgentString = desktopUserAgent
                        cacheMode = WebSettings.LOAD_DEFAULT
                        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    }

                    cookieSetup(this)

                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                            showLoading = true
                            super.onPageStarted(view, url, favicon)
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            showLoading = false
                            super.onPageFinished(view, url)
                        }
                    }

                    loadUrl("https://web.whatsapp.com")
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        if (showLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SpaceDarkBgStart.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(
                        color = CyberEmerald,
                        strokeWidth = 4.dp,
                        modifier = Modifier.size(50.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Memuat Fitur WA Web Akun $sessionID...",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Pastikan koneksi internet Anda stabil",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

private fun cookieSetup(webView: WebView) {
    val cookieManager = CookieManager.getInstance()
    cookieManager.setAcceptCookie(true)
    cookieManager.setAcceptThirdPartyCookies(webView, true)
}

// TAB 2: Direct Chat Screen (WhatsApp Direct dial without saving number)
@Composable
fun DirectChatTab(viewModel: WhatsDualViewModel) {
    val context = LocalContext.current
    val phoneCode by viewModel.directPhoneCode.collectAsState()
    val phoneNumber by viewModel.directPhoneNumber.collectAsState()
    val message by viewModel.directMessage.collectAsState()
    val contactHistory by viewModel.contactHistory.collectAsState()
    val focusManager = LocalFocusManager.current

    val codeOptions = listOf("+62", "+60", "+65", "+91", "+1", "+44", "+81")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Direct format form card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Kirim Pesan Tanpa Simpan Kontak",
                    color = CyberEmerald,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Langsung masuk chat WA tanpa menyimpan nomor telepon ke buku alamat Anda.",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                )

                // Input fields inside beautiful glassy text field
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    var dropDownExpanded by remember { mutableStateOf(false) }

                    // Flag layout selector
                    Box(
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                            .clickable { dropDownExpanded = true }
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "$phoneCode ", color = Color.White, fontWeight = FontWeight.Bold)
                            Icon(Icons.Default.ArrowDropDown, null, tint = Color.White)
                        }
                        DropdownMenu(
                            expanded = dropDownExpanded,
                            onDismissRequest = { dropDownExpanded = false },
                            modifier = Modifier.background(SpaceDarkBgEnd)
                        ) {
                            codeOptions.forEach { code ->
                                DropdownMenuItem(
                                    text = { Text(text = code, color = Color.White) },
                                    onClick = {
                                        viewModel.directPhoneCode.value = code
                                        dropDownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Main Phone input
                    OutlinedTextField(
                        value = phoneNumber,
                        onValueChange = { viewModel.directPhoneNumber.value = it },
                        label = { Text("Nomor HP (Contoh: 81234567)") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("direct_phone_input"),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberEmerald,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                            focusedLabelColor = CyberEmerald,
                            unfocusedLabelColor = Color.White.copy(alpha = 0.6f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Custom quick message
                OutlinedTextField(
                    value = message,
                    onValueChange = { viewModel.directMessage.value = it },
                    label = { Text("Pesan Tambahan (Opsional)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .testTag("direct_msg_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyberCyan,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                        focusedLabelColor = CyberCyan,
                        unfocusedLabelColor = Color.White.copy(alpha = 0.6f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                ClayButton(
                    onClick = {
                        val cleanedNum = phoneNumber.filter { it.isDigit() }
                        if (cleanedNum.isEmpty()) {
                            Toast.makeText(context, "Mohon masukkan nomor HP terlebih dahulu", Toast.LENGTH_SHORT).show()
                            return@ClayButton
                        }
                        val prefix = phoneCode.filter { it.isDigit() || it == '+' }
                        
                        // Assemble the full international direct dialing number
                        var fullNumber = "$prefix$cleanedNum".replace("+", "")
                        if (fullNumber.startsWith("620")) {
                            fullNumber = "62" + fullNumber.substring(3)
                        } else if (fullNumber.startsWith("62") && cleanedNum.startsWith("0")) {
                            fullNumber = "62" + cleanedNum.substring(1)
                        }

                        val waUri = "https://api.whatsapp.com/send?phone=$fullNumber&text=" + Uri.encode(message)
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(waUri))
                        
                        try {
                            context.startActivity(intent)
                            viewModel.logDirectChat(fullNumber)
                        } catch (e: Exception) {
                            Toast.makeText(context, "Aplikasi WhatsApp tidak ditemukan", Toast.LENGTH_SHORT).show()
                        }
                        focusManager.clearFocus()
                    },
                    text = "Buka Chat WhatsApp",
                    icon = Icons.Default.Chat,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "btn_direct_send"
                )
            }
        }

        // Direct History Item list header
        item {
            Text(
                text = "Riwayat Kontak Instan",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        if (contactHistory.isEmpty()) {
            item {
                ClayCard(backgroundColor = Color.White.copy(alpha = 0.05f)) {
                    Text(
                        text = "Belum Ada Riwayat Kontak",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            items(contactHistory) { contact ->
                HistoryContactItem(
                    contact = contact,
                    onRedial = {
                        val waUri = "https://api.whatsapp.com/send?phone=${contact.phoneNumber}"
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(waUri))
                        try {
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            Toast.makeText(context, "Aplikasi WhatsApp tidak ditemukan", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onDelete = { viewModel.deleteContact(contact) }
                )
            }
        }
    }
}

@Composable
fun HistoryContactItem(
    contact: SavedContact,
    onRedial: () -> Unit,
    onDelete: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
            .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
            .clickable(onClick = onRedial)
            .padding(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(CyberEmerald.copy(alpha = 0.2f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Phone, null, tint = CyberEmerald, modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = contact.contactName,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "+${contact.phoneNumber}",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Hapus Kontak",
                    tint = ClayPink.copy(alpha = 0.8f)
                )
            }
        }
    }
}

// TAB 3: WA Tools (Text Repeater, Fancy fonts, and offline QR Code builder)
@Composable
fun WaToolsTab(viewModel: WhatsDualViewModel) {
    var subToolSelection by remember { mutableStateOf(0) } // 0: Text Repeater, 1: Fancy Font, 2: QR Generator

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Selection pills Glass Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Pilih Alat WhatsApp",
                    color = CyberEmerald,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val pActiveBtnColor = CyberEmerald
                    val pInactiveBtnColor = Color.White.copy(alpha = 0.1f)
                    
                    Button(
                        onClick = { subToolSelection = 0 },
                        colors = ButtonDefaults.buttonColors(containerColor = if (subToolSelection == 0) pActiveBtnColor else pInactiveBtnColor),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Text(
                            text = "Repeater",
                            color = if (subToolSelection == 0) SpaceDarkBgStart else Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = { subToolSelection = 1 },
                        colors = ButtonDefaults.buttonColors(containerColor = if (subToolSelection == 1) pActiveBtnColor else pInactiveBtnColor),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Text(
                            text = "Font Unik",
                            color = if (subToolSelection == 1) SpaceDarkBgStart else Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = { subToolSelection = 2 },
                        colors = ButtonDefaults.buttonColors(containerColor = if (subToolSelection == 2) pActiveBtnColor else pInactiveBtnColor),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Text(
                            text = "QR Code",
                            color = if (subToolSelection == 2) SpaceDarkBgStart else Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Display targeted tools dynamically and robustly
        item {
            when (subToolSelection) {
                0 -> TextRepeaterLayout(viewModel)
                1 -> FancyFontLayout(viewModel)
                2 -> QrCodeGeneratorLayout(viewModel)
            }
        }
    }
}

// Sub Tool: Text Repeater Column Content Refactored as standard composable
@Composable
fun TextRepeaterLayout(viewModel: WhatsDualViewModel) {
    val repeaterText by viewModel.repeaterText.collectAsState()
    val repeaterCountStr by viewModel.repeaterCountStr.collectAsState()
    val repeaterNewline by viewModel.repeaterNewline.collectAsState()
    val repeaterResult by viewModel.repeaterResult.collectAsState()
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "🚀 Pengulang Teks (Text Repeater)",
                color = CyberCyan,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Tulis satu kata/kalimat lalu ulangi hingga ribuan kali secara kilat untuk mengirim spam di WhatsApp.",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
            )

            OutlinedTextField(
                value = repeaterText,
                onValueChange = { viewModel.repeaterText.value = it },
                label = { Text("Tulis kata yang ingin diulang") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rep_text_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyberCyan,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = repeaterCountStr,
                    onValueChange = { viewModel.repeaterCountStr.value = it },
                    label = { Text("Jumlah Ulang (Max 5K)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("rep_count_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyberCyan,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp)
                )

                // Toggle for Newline separating
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(text = "Baris Baru", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Switch(
                        checked = repeaterNewline,
                        onCheckedChange = { viewModel.repeaterNewline.value = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CyberCyan,
                            checkedTrackColor = CyberCyan.copy(alpha = 0.4f)
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            ClayButton(
                onClick = { viewModel.runRepeater() },
                backgroundColor = CyberCyan,
                textColor = SpaceDarkBgStart,
                text = "Ulangi Teks Sekarang",
                icon = Icons.Default.Transform,
                modifier = Modifier.fillMaxWidth(),
                testTag = "btn_rep_execute"
            )
        }

        if (repeaterResult.isNotEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Hasil Teks Ulang",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        // Quick Copy button Click
                        IconButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("Repeated Text", repeaterResult)
                                clipboard.setPrimaryClip(clip)
                                Toast.makeText(context, "Berhasil disalin ke Clipboard!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .background(Color.White.copy(alpha = 0.1f), CircleShape)
                                .size(34.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                        }

                        // Quick Share external
                        IconButton(
                            onClick = {
                                val shareIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, repeaterResult)
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Bagikan Teks"))
                            },
                            modifier = Modifier
                                .background(Color.White.copy(alpha = 0.1f), CircleShape)
                                .size(34.dp)
                        ) {
                            Icon(Icons.Default.Share, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 200.dp)
                        .background(Color.Black.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp)
                ) {
                    Text(
                        text = repeaterResult,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

// Sub Tool: Fancy Font Screen List Grid Refactored as standard composable
@Composable
fun FancyFontLayout(viewModel: WhatsDualViewModel) {
    val fontInputText by viewModel.fontSourceText.collectAsState()
    val fancyList by viewModel.fancyFontsList.collectAsState()
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "✨ Font Unik & Estetik",
                color = CyberEmerald,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Ubah ketikan teks standar menjadi kumpulan font estetik bersandi tebal, miring, dsb untuk status WA.",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
            )

            OutlinedTextField(
                value = fontInputText,
                onValueChange = {
                    viewModel.fontSourceText.value = it
                    viewModel.generateFonts(it)
                },
                label = { Text("Ketik kata estetik...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("font_orig_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyberEmerald,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp)
            )
        }

        // List of dynamic generated fancy styles
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            fancyList.forEach { fontPair ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White.copy(alpha = 0.07f), RoundedCornerShape(16.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = fontPair.first,
                                color = CyberCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = fontPair.second,
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        IconButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("Fancy Font", fontPair.second)
                                clipboard.setPrimaryClip(clip)
                                Toast.makeText(context, "Selesai disalin!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .background(Color.White.copy(alpha = 0.08f), CircleShape)
                                .size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Salin Teks",
                                tint = CyberEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// Sub Tool: QR Code Builder Refactored as standard composable
@Composable
fun QrCodeGeneratorLayout(viewModel: WhatsDualViewModel) {
    val qrInputText by viewModel.qrInputText.collectAsState()
    val generatedQrBitmap by viewModel.generatedQrBitmap.collectAsState()
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "📱 Kode QR Generator Mandiri",
                color = CyberCyan,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Buat gambar QR Code instan secara offline dari tautan website, nomor wa, atau teks biasa.",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
            )

            OutlinedTextField(
                value = qrInputText,
                onValueChange = {
                    viewModel.qrInputText.value = it
                    viewModel.generateQR(it)
                },
                label = { Text("Teks QR (Contoh: No HP / Link WA)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("qr_txt_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyberCyan,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Real-time drawn output card
            if (generatedQrBitmap != null) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(240.dp)
                            .background(Color.White, RoundedCornerShape(20.dp))
                            .border(3.dp, CyberCyan, RoundedCornerShape(20.dp))
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = generatedQrBitmap!!.asImageBitmap(),
                            contentDescription = "Hasil QR Code",
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Scan QR ini di HP lain untuk membaca link Anda.",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

// TAB 4: Quick Templates Hub (Indonesian preconfigured responses using local Room database)
@Composable
fun QuickTemplatesTab(viewModel: WhatsDualViewModel) {
    val context = LocalContext.current
    val quickReplies by viewModel.quickReplies.collectAsState()
    
    // Category tabs
    var activeCategory by remember { mutableStateOf("Semua") }
    val categories = listOf("Semua", "Umum", "Format Toko", "Transaksi", "Personal / Sibuk")

    // Input state Dialog container
    var showAddDialog by remember { mutableStateOf(false) }
    var inputTitle by remember { mutableStateOf("") }
    var inputContent by remember { mutableStateOf("") }
    var inputCategory by remember { mutableStateOf("Umum") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        // Floating action button inside clay highlight
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Bank Templates Pesan Cepat",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black
            )

            // Clay Floating action-adder button
            Button(
                onClick = { showAddDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = CyberEmerald),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Default.Add, null, tint = SpaceDarkBgStart)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Tambah", color = SpaceDarkBgStart, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        // Horizontal Category Tab selectors
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            categories.forEach { category ->
                val isActive = activeCategory == category
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isActive) CyberEmerald else Color.White.copy(alpha = 0.08f))
                        .border(1.dp, if (isActive) Color.White else Color.White.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                        .clickable { activeCategory = category }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = category,
                        color = if (isActive) SpaceDarkBgStart else Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // List display of active items
        val filteredList = if (activeCategory == "Semua") {
            quickReplies
        } else {
            quickReplies.filter { it.category == activeCategory }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filteredList.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Outlined.ChatBubble, null, tint = Color.White.copy(alpha = 0.3f), modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Kategori ini masih kosong",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 14.sp
                        )
                    }
                }
            } else {
                items(filteredList) { template ->
                    TemplateItemCard(
                        template = template,
                        onCopy = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("Template WA", template.content)
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, "Template disalin!", Toast.LENGTH_SHORT).show()
                        },
                        onDelete = { viewModel.deleteQuickReply(template) }
                    )
                }
            }
        }
    }

    // Modal adding Dialog layout
    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Tambah Pesan Cepat Baru", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = inputTitle,
                        onValueChange = { inputTitle = it },
                        label = { Text("Judul Pintasan (Contoh: Info BCA)") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberEmerald,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = inputContent,
                        onValueChange = { inputContent = it },
                        label = { Text("Isi Pesan") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberEmerald,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                    )

                    // Simple select dropdown simulated
                    var categorySelectorExpanded by remember { mutableStateOf(false) }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                            .clickable { categorySelectorExpanded = true }
                            .padding(14.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Kategori: $inputCategory", color = Color.White)
                            Icon(Icons.Default.ArrowDropDown, null, tint = Color.White)
                        }

                        DropdownMenu(
                            expanded = categorySelectorExpanded,
                            onDismissRequest = { categorySelectorExpanded = false },
                            modifier = Modifier.background(SpaceDarkBgEnd)
                        ) {
                            categories.filter { it != "Semua" }.forEach { catItem ->
                                DropdownMenuItem(
                                    text = { Text(catItem, color = Color.White) },
                                    onClick = {
                                        inputCategory = catItem
                                        categorySelectorExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (inputTitle.trim().isEmpty() || inputContent.trim().isEmpty()) {
                            Toast.makeText(context, "Judul dan isi tidak boleh kosong", Toast.LENGTH_SHORT).show()
                            return@TextButton
                        }
                        viewModel.addQuickReply(inputTitle.trim(), inputContent.trim(), inputCategory)
                        showAddDialog = false
                        inputTitle = ""
                        inputContent = ""
                    }
                ) {
                    Text("SIMPAN", color = CyberEmerald, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("BATAL", color = ClayPink)
                }
            },
            containerColor = SpaceDarkBgEnd,
            shape = RoundedCornerShape(24.dp)
        )
    }
}

@Composable
fun TemplateItemCard(
    template: QuickReply,
    onCopy: () -> Unit,
    onDelete: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
            .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(CyberCyan.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = template.category,
                            color = CyberCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = template.title,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.08f), CircleShape)
                            .size(32.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, null, tint = CyberEmerald, modifier = Modifier.size(14.dp))
                    }

                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.08f), CircleShape)
                            .size(32.dp)
                    ) {
                        Icon(Icons.Default.Delete, null, tint = ClayPink, modifier = Modifier.size(14.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = template.content,
                color = Color.White.copy(alpha = 0.82f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 18.sp
            )
        }
    }
}

// --------------------- NAVIGATION BOTTOM BAR ---------------------

@Composable
fun WhatsDualBottomNav(
    currentTab: WAAppTab,
    onTabSelect: (WAAppTab) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .height(72.dp)
            .background(Color(0xE60D131A))
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(Color(0x33FFFFFF), Color.Transparent)
                ),
                shape = androidx.compose.ui.graphics.RectangleShape
            )
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            WhatsDualNavItem(
                icon = Icons.Default.Public,
                label = "WA Ganda",
                isActive = currentTab == WAAppTab.DUAL_WA,
                onClick = { onTabSelect(WAAppTab.DUAL_WA) },
                activeColor = CyberEmerald
            )

            WhatsDualNavItem(
                icon = Icons.Default.Chat,
                label = "Direct Chat",
                isActive = currentTab == WAAppTab.DIRECT_CHAT,
                onClick = { onTabSelect(WAAppTab.DIRECT_CHAT) },
                activeColor = CyberCyan
            )

            WhatsDualNavItem(
                icon = Icons.Default.Build,
                label = "Alat WA",
                isActive = currentTab == WAAppTab.WA_TOOLS,
                onClick = { onTabSelect(WAAppTab.WA_TOOLS) },
                activeColor = CyberEmerald
            )

            WhatsDualNavItem(
                icon = Icons.Default.LibraryBooks,
                label = "Quick Template",
                isActive = currentTab == WAAppTab.QUICK_TEMPLATES,
                onClick = { onTabSelect(WAAppTab.QUICK_TEMPLATES) },
                activeColor = CyberCyan
            )
        }
    }
}

@Composable
fun WhatsDualNavItem(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
    activeColor: Color
) {
    val scale = if (isActive) 1.1f else 1.0f
    
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isActive) activeColor else Color.White.copy(alpha = 0.5f),
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = if (isActive) Color.White else Color.White.copy(alpha = 0.5f),
            fontSize = 11.sp,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
        )
    }
}
