package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.GoogleAuthManager
import com.example.data.model.UserPreferences
import com.example.legal.DayNoteLegalConfig
import com.example.legal.LegalDocumentType
import com.example.ui.components.EditorialCard
import com.example.ui.components.LegalDocumentDialog
import com.example.ui.components.SkeletonBox
import com.example.ui.components.StaggeredEntrance
import com.google.firebase.auth.FirebaseUser

@Composable
fun LoginScreen(
    preferences: UserPreferences,
    onGoogleAuthSuccess: (user: FirebaseUser, acceptedTerms: Boolean) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val docsBaseUrl = remember(context) { DayNoteLegalConfig.baseUrlFromContext(context) }

    var acceptedTerms by remember(preferences.acceptedPrivacyAndTerms) {
        mutableStateOf(preferences.acceptedPrivacyAndTerms)
    }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var activeLegalDocType by remember { mutableStateOf<LegalDocumentType?>(null) }

    LaunchedEffect(Unit) {
        if (preferences.acceptedPrivacyAndTerms) {
            GoogleAuthManager.attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = { user -> onGoogleAuthSuccess(user, true) },
                onUnauthenticated = { /* Wait for interactive Google Sign-In button tap */ }
            )
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.16f)
                        )
                    )
                )
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 500.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                StaggeredEntrance(index = 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(188.dp)
                            .clip(RoundedCornerShape(24.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_editorial_banner_1796457045883),
                            contentDescription = "DayNote Personal Journal",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.68f)
                                        )
                                    )
                                )
                                .padding(20.dp),
                            contentAlignment = Alignment.BottomStart
                        ) {
                            Column {
                                Text(
                                    text = "DayNote",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = Color.White
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Your Days. Your Stories. Your Memories.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.92f)
                                )
                            }
                        }
                    }
                }

                StaggeredEntrance(index = 1) {
                    EditorialCard(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.94f),
                        contentPadding = 20.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Welcome to DayNote",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Sign in with your Google account to unlock your private diary, memories, mood logs, and habits.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(Modifier.height(18.dp))

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            acceptedTerms = !acceptedTerms
                                            errorMessage = null
                                        }
                                        .padding(vertical = 4.dp)
                                ) {
                                    Checkbox(
                                        checked = acceptedTerms,
                                        onCheckedChange = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            acceptedTerms = it
                                            errorMessage = null
                                        },
                                        modifier = Modifier.testTag("login_terms_checkbox")
                                    )
                                    Text(
                                        text = "I have read and agree to the DayNote Privacy Policy and Terms & Conditions.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TextButton(
                                        onClick = { activeLegalDocType = LegalDocumentType.PRIVACY_POLICY },
                                        modifier = Modifier.testTag("login_privacy_inline_btn")
                                    ) {
                                        Text("Read Privacy Policy")
                                    }
                                    TextButton(
                                        onClick = { activeLegalDocType = LegalDocumentType.TERMS_AND_CONDITIONS },
                                        modifier = Modifier.testTag("login_terms_inline_btn")
                                    ) {
                                        Text("Read Terms")
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = errorMessage != null,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            if (errorMessage != null) {
                                Column {
                                    Spacer(Modifier.height(12.dp))
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = errorMessage!!,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(18.dp))

                        val btnInteraction = remember { MutableInteractionSource() }
                        val pressed by btnInteraction.collectIsPressedAsState()
                        val scale by animateFloatAsState(
                            targetValue = if (pressed && !isLoading) 0.97f else 1f,
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                            label = "login_btn_scale"
                        )

                        Button(
                            onClick = {
                                if (!acceptedTerms) {
                                    errorMessage = "Please accept the Privacy Policy and Terms & Conditions to continue."
                                    return@Button
                                }
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                errorMessage = null
                                isLoading = true
                                GoogleAuthManager.onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onAuthSuccess = { user ->
                                        isLoading = false
                                        onGoogleAuthSuccess(user, true)
                                    },
                                    onAuthError = { msg ->
                                        isLoading = false
                                        errorMessage = msg
                                    },
                                    onAuthCancelled = {
                                        isLoading = false
                                    }
                                )
                            },
                            enabled = !isLoading,
                            interactionSource = btnInteraction,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                }
                                .testTag("google_sign_in_btn")
                        ) {
                            if (isLoading) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SkeletonBox(modifier = Modifier.size(20.dp), cornerRadius = 10.dp)
                                    Text("Signing in…", style = MaterialTheme.typography.labelLarge)
                                }
                            } else {
                                GoogleGMark(modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "Sign in with Google",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                StaggeredEntrance(index = 2) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Your journal entries, memories, and attachments stay stored privately on your device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Start
                        )
                    }
                }
            }
        }
    }

    activeLegalDocType?.let { docType ->
        val doc = remember(docType, docsBaseUrl) { DayNoteLegalConfig.getDocument(docType, docsBaseUrl) }
        LegalDocumentDialog(
            document = doc,
            onOpenGithubUrl = { url -> DayNoteLegalConfig.openExternalUrl(context, url, onNotify) },
            onCopyGithubUrl = { url -> DayNoteLegalConfig.copyUrlToClipboard(context, doc.title, url, onNotify) },
            onNotify = onNotify,
            showPlayConsoleTools = false,
            onDismiss = { activeLegalDocType = null }
        )
    }
}

@Composable
private fun GoogleGMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.18f
        val pad = stroke / 2f
        val arcSize = Size(size.width - stroke, size.height - stroke)
        val topLeft = Offset(pad, pad)

        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 215f,
            sweepAngle = 105f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 140f,
            sweepAngle = 75f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 45f,
            sweepAngle = 95f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -5f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.52f, size.height * 0.50f),
            end = Offset(size.width - pad, size.height * 0.50f),
            strokeWidth = stroke,
            cap = StrokeCap.Butt
        )
    }
}
