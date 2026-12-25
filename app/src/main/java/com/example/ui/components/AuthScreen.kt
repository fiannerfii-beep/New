package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.FreshBlue
import com.example.ui.theme.FreshBlueDeep
import com.example.ui.theme.FreshBlueSoft
import com.example.ui.theme.FreshPink
import com.example.ui.theme.FreshPinkBright
import com.example.ui.theme.FreshPinkContainer
import com.example.ui.theme.FreshPinkDeep
import com.example.ui.theme.FreshPinkOnContainer
import com.example.ui.theme.FreshPinkSoft
import com.example.ui.theme.FreshSkyBlue
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: () -> Unit
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Konteks Activity tidak tersedia untuk login Google.")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Konfigurasi Google Sign-In belum ditemukan (default_web_client_id).")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Tipe kredensial tidak didukung.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Gagal masuk dengan Google. Coba lagi.")
        }
    }
}

fun performSignOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onComplete()
            }
        }
    }
}

private enum class CredentialMode(
    val label: String,
    val emoji: String,
    val inputLabel: String,
    val placeholder: String,
    val keyboardType: KeyboardType
) {
    PHONE("No. HP", "📱", "Nomor HP / WhatsApp", "0812xxxxxxxx", KeyboardType.Phone),
    EMAIL("Email", "📧", "Alamat Email", "toko@domain.com", KeyboardType.Email),
    USER_ID("User ID", "🆔", "User ID / Username", "kasir_utama", KeyboardType.Ascii)
}

private val highlightFeatures = listOf(
    "⚡ Kasir Kilat",
    "🔄 Offline & Online",
    "🖨️ Struk 58/80mm",
    "🔐 Shift & Laci",
    "📊 Laba Rugi",
    "💬 Struk WA"
)

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoadingGoogle by remember { mutableStateOf(false) }
    var authTab by remember { mutableIntStateOf(0) } // 0 = No. HP/Email/ID, 1 = Info Google Instan
    var credMode by remember { mutableStateOf(CredentialMode.PHONE) }
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var rememberAccount by remember { mutableStateOf(true) }
    var infoBanner by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {}
        )
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_auth_hero)
    } else null

    fun triggerGoogleSignIn() {
        focusManager.clearFocus()
        isLoadingGoogle = true
        errorMessage = null
        infoBanner = null
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = {
                isLoadingGoogle = false
                onAuthSuccess()
            },
            onAuthError = { msg ->
                isLoadingGoogle = false
                errorMessage = msg
            },
            onAuthCancelled = {
                isLoadingGoogle = false
            }
        )
    }

    fun handleCredentialSubmit() {
        focusManager.clearFocus()
        errorMessage = null
        infoBanner = null
        val trimmed = identifier.trim()
        when {
            trimmed.isEmpty() -> {
                errorMessage = "Masukkan ${credMode.label} terlebih dahulu."
            }
            credMode == CredentialMode.EMAIL && !trimmed.contains("@") -> {
                errorMessage = "Format email belum valid (contoh: nama@toko.com)."
            }
            credMode == CredentialMode.PHONE && trimmed.filter { it.isDigit() }.length < 9 -> {
                errorMessage = "Nomor HP minimal 9 digit angka."
            }
            password.length < 6 -> {
                errorMessage = "Password minimal 6 karakter."
            }
            else -> {
                infoBanner = "Login dengan ${credMode.label} & password belum aktif di server cloud. " +
                    "Aktifkan provider Email/Password atau Phone di Firebase Console proyek ini, " +
                    "atau gunakan tombol \"Masuk dengan Google\" di bawah untuk akses instan & sinkron otomatis."
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(FreshBlueSoft, FreshPinkSoft, Color.White)
                )
            )
            .imePadding()
            .verticalScroll(rememberScrollState())
    ) {
        // --- Full-Bleed Fresh Blue & Pink Hero Header ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(255.dp)
        ) {
            AsyncImage(
                model = R.drawable.img_auth_hero,
                contentDescription = "Ilustrasi kasir POS KasirKita",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Fresh Blue → Sky → Pink Gradient Scrim
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                FreshBlueDeep.copy(alpha = 0.82f),
                                FreshBlue.copy(alpha = 0.48f),
                                FreshPink.copy(alpha = 0.82f)
                            )
                        )
                    )
            )

            // Top Brand Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = Color.White.copy(alpha = 0.96f),
                        shape = RoundedCornerShape(14.dp),
                        shadowElevation = 6.dp,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(listOf(FreshBlue.copy(alpha = 0.12f), FreshPink.copy(alpha = 0.18f)))
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Storefront,
                                contentDescription = "Logo KasirKita",
                                tint = FreshBlue,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "KasirKita POS",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "✨ Fresh, Cepat & Praktis",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }

                Surface(
                    color = FreshPink.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(50.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "☁️ Auto-Sync",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Bottom Overlay Greeting
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 20.dp, end = 20.dp, bottom = 36.dp)
            ) {
                Text(
                    text = "Selamat Datang! 👋💖",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Kelola kasir, stok, shift & barang terlaris lebih seru.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.94f)
                )
            }
        }

        // --- Overlapping Fresh Pastel Blue-Pink Login Sheet ---
        Surface(
            color = Color.Transparent,
            shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-24).dp)
                .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(FreshBlueSoft, FreshPinkSoft, Color.White)
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Horizontal Highlight Feature Pills
                LazyRow(
                    contentPadding = PaddingValues(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(highlightFeatures) { feat ->
                        val isPink = highlightFeatures.indexOf(feat) % 2 == 1
                        Surface(
                            color = if (isPink) FreshPinkContainer else Color(0xFFDBEAFE),
                            shape = RoundedCornerShape(50.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isPink) FreshPinkBright.copy(alpha = 0.45f) else FreshSkyBlue.copy(alpha = 0.55f)
                            )
                        ) {
                            Text(
                                text = feat,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isPink) FreshPinkOnContainer else FreshBlueDeep,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Segmented Auth Mode Switcher (Blue / Pink)
                Surface(
                    color = Color.White.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, FreshBlue.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp)
                    ) {
                        AuthModePill(
                            label = "🔑 ID / HP / Email",
                            selected = authTab == 0,
                            activeColor = FreshBlue,
                            onClick = { authTab = 0; errorMessage = null; infoBanner = null },
                            modifier = Modifier.weight(1f).testTag("auth_tab_credentials")
                        )
                        AuthModePill(
                            label = "🌸 Login Google",
                            selected = authTab == 1,
                            activeColor = FreshPink,
                            onClick = { authTab = 1; errorMessage = null; infoBanner = null },
                            modifier = Modifier.weight(1f).testTag("auth_tab_google")
                        )
                    }
                }

                // Elevated Form Area
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(24.dp),
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, FreshBlue.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AnimatedContent(
                        targetState = authTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "auth_tab_content"
                    ) { tab ->
                        if (tab == 0) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Masuk dengan Akun",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = FreshBlueDeep
                                    )
                                    Surface(
                                        color = FreshPinkContainer,
                                        shape = RoundedCornerShape(50.dp)
                                    ) {
                                        Text(
                                            text = "Perlu Setup Server",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = FreshPinkOnContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                // Phone / Email / User ID Selector Chips
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    CredentialMode.entries.forEach { mode ->
                                        FilterChip(
                                            selected = credMode == mode,
                                            onClick = {
                                                credMode = mode
                                                identifier = ""
                                                errorMessage = null
                                            },
                                            label = {
                                                Text(
                                                    text = "${mode.emoji} ${mode.label}",
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = FreshPinkContainer,
                                                selectedLabelColor = FreshPinkOnContainer
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("auth_method_${mode.name.lowercase()}")
                                        )
                                    }
                                }

                                // Identifier Field (No HP / Email / User ID)
                                OutlinedTextField(
                                    value = identifier,
                                    onValueChange = { raw ->
                                        identifier = if (credMode == CredentialMode.PHONE) {
                                            raw.filter { it.isDigit() || it == '+' || it == ' ' || it == '-' }
                                        } else raw
                                        errorMessage = null
                                    },
                                    label = { Text(credMode.inputLabel) },
                                    placeholder = { Text(credMode.placeholder) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = when (credMode) {
                                                CredentialMode.PHONE -> Icons.Rounded.PhoneAndroid
                                                CredentialMode.EMAIL -> Icons.Rounded.Email
                                                CredentialMode.USER_ID -> Icons.Rounded.Badge
                                            },
                                            contentDescription = credMode.label,
                                            tint = FreshBlue
                                        )
                                    },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = credMode.keyboardType,
                                        imeAction = ImeAction.Next
                                    ),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = FreshBlue,
                                        unfocusedBorderColor = FreshBlue.copy(alpha = 0.25f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_identifier_input")
                                )

                                // Password Field
                                OutlinedTextField(
                                    value = password,
                                    onValueChange = { password = it; errorMessage = null },
                                    label = { Text("Password") },
                                    placeholder = { Text("Minimal 6 karakter") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = "Password",
                                            tint = FreshPink
                                        )
                                    },
                                    trailingIcon = {
                                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                            Icon(
                                                imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = if (passwordVisible) "Sembunyikan password" else "Lihat password",
                                                tint = FreshPink
                                            )
                                        }
                                    },
                                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(onDone = { handleCredentialSubmit() }),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = FreshPink,
                                        unfocusedBorderColor = FreshPink.copy(alpha = 0.25f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_password_input")
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { rememberAccount = !rememberAccount }
                                            .padding(end = 6.dp)
                                    ) {
                                        Checkbox(
                                            checked = rememberAccount,
                                            onCheckedChange = { rememberAccount = it },
                                            colors = androidx.compose.material3.CheckboxDefaults.colors(
                                                checkedColor = FreshPink
                                            )
                                        )
                                        Text(
                                            text = "Ingat saya",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = FreshBlueDeep
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            infoBanner = "Untuk reset password No. HP/Email, kelola akun melalui Firebase Console proyek ini atau langsung masuk menggunakan Google."
                                        }
                                    ) {
                                        Text("Lupa password?", style = MaterialTheme.typography.labelMedium, color = FreshBlue)
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Brush.horizontalGradient(listOf(FreshBlue, FreshPink)))
                                        .clickable { handleCredentialSubmit() }
                                        .testTag("auth_password_submit_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Masuk dengan ${credMode.label} →",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(FreshBlue, FreshPink)))
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudDone,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                Text(
                                    text = "Masuk 1-Ketuk & Langsung Jualan ✨",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = FreshBlueDeep,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Cukup pilih akun Google tanpa repot menghafal password. Produk, member, shift, dan laporan langsung tersinkronisasi aman ke cloud.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF475569),
                                    textAlign = TextAlign.Center
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    MiniBenefitPill("🔒 Aman", FreshBlueSoft, FreshBlueDeep, Modifier.weight(1f))
                                    MiniBenefitPill("⚡ Instan", FreshPinkContainer, FreshPinkOnContainer, Modifier.weight(1f))
                                    MiniBenefitPill("☁️ Backup", FreshBlueSoft, FreshBlueDeep, Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // Inline Validation Error or Honest Setup Notice
                AnimatedVisibility(visible = errorMessage != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "⚠️ ${errorMessage.orEmpty()}",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                AnimatedVisibility(visible = infoBanner != null) {
                    Surface(
                        color = FreshPinkContainer,
                        contentColor = FreshPinkOnContainer,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, FreshPinkBright.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = FreshPinkDeep,
                                modifier = Modifier.size(18.dp).padding(top = 1.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = infoBanner.orEmpty(),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                // Divider before Primary Cloud Auth CTA
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = FreshBlue.copy(alpha = 0.18f))
                    Text(
                        text = "  atau masuk instan  ",
                        style = MaterialTheme.typography.labelSmall,
                        color = FreshBlueDeep.copy(alpha = 0.7f)
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f), color = FreshPink.copy(alpha = 0.25f))
                }

                // Active Credential Manager Google Sign-In CTA (Blue/Pink)
                if (authTab == 1) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.horizontalGradient(listOf(FreshBlue, FreshPink)))
                            .clickable(enabled = !isLoadingGoogle) { triggerGoogleSignIn() }
                            .testTag("google_sign_in_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GoogleButtonInner(isLoading = isLoadingGoogle, tint = Color.White)
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = { triggerGoogleSignIn() },
                        enabled = !isLoadingGoogle,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.5.dp, Brush.horizontalGradient(listOf(FreshBlue, FreshPink))),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.White,
                            contentColor = FreshBlueDeep
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        GoogleButtonInner(isLoading = isLoadingGoogle, tint = FreshBlue)
                    }
                }

                // Trust Footer
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = FreshPink,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Data toko tersimpan aman & terisolasi per akun 🛡️",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF475569)
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthModePill(
    label: String,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = if (selected) activeColor else Color.Transparent,
        shape = RoundedCornerShape(12.dp),
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier.height(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else Color(0xFF475569),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MiniBenefitPill(
    text: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp)
        )
    }
}

@Composable
private fun GoogleButtonInner(isLoading: Boolean, tint: Color) {
    if (isLoading) {
        CircularProgressIndicator(
            color = tint,
            strokeWidth = 2.dp,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text("Menghubungkan Akun...", color = tint, fontWeight = FontWeight.SemiBold)
    } else {
        Icon(
            imageVector = Icons.Rounded.AccountCircle,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = "Masuk dengan Google",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = tint
        )
    }
}
