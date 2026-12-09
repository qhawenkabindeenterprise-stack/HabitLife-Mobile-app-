package com.example.ui.components

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.auth.AuthResult
import com.example.auth.AuthSessionManager
import com.example.auth.FirebaseAuthService
import com.example.subscription.SubscriptionState
import com.example.update.AppUpdateStatus
import com.example.ui.theme.CoralWarning
import com.example.ui.theme.GlowSky
import com.example.ui.theme.LilacLight
import com.example.ui.theme.LilacPrimary
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.TextMutedLavender
import com.example.ui.theme.TextWhite
import com.example.ui.theme.TwilightBorder
import com.example.ui.theme.TwilightSurface
import com.example.ui.theme.TwilightSurfaceElevated
import kotlinx.coroutines.launch

@Composable
fun AuthModalDialog(
    subscriptionState: SubscriptionState = SubscriptionState(),
    appUpdateStatus: AppUpdateStatus = AppUpdateStatus.Idle,
    onDismiss: () -> Unit,
    onLoginSuccess: (name: String, email: String, method: String) -> Unit,
    onOpenCreateAccount: () -> Unit = {},
    onOpenManagePayments: () -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
    onInstallUpdate: () -> Unit = {}
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()

    var currentUser by remember { mutableStateOf(FirebaseAuthService.currentUser) }
    var savedSession by remember { mutableStateOf(AuthSessionManager.getSavedLoginSession(context)) }
    var showPrivacyPolicy by remember { mutableStateOf(false) }
    var showDeleteAccountConfirm by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val isSignedIn = currentUser != null

    if (showPrivacyPolicy) {
        PrivacyPolicyDialog(onDismiss = { showPrivacyPolicy = false })
    }

    if (showDeleteAccountConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountConfirm = false },
            title = {
                Text(
                    text = "Delete Account & All Data?",
                    fontWeight = FontWeight.Bold,
                    color = CoralWarning
                )
            },
            text = {
                Text(
                    text = "In compliance with Google Play Policy, this will permanently erase your Firebase account, cloud profile, habit logs, and streaks. This action cannot be reversed.",
                    color = TextWhite,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteAccountConfirm = false
                        isLoading = true
                        errorMessage = null
                        scope.launch {
                            val result = FirebaseAuthService.deleteAccount(context)
                            isLoading = false
                            when (result) {
                                is AuthResult.Success -> {
                                    currentUser = FirebaseAuthService.currentUser
                                    savedSession = AuthSessionManager.getSavedLoginSession(context)
                                    onLoginSuccess("Guest", "", "Account Deleted")
                                    onDismiss()
                                }
                                is AuthResult.Error -> {
                                    errorMessage = result.message
                                }
                                AuthResult.Cancelled -> Unit
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralWarning)
                ) {
                    Text("Delete Permanently", color = TextWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountConfirm = false }) {
                    Text("Cancel", color = TextMutedLavender)
                }
            },
            containerColor = TwilightSurface,
            shape = RoundedCornerShape(20.dp)
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
                .testTag("auth_modal_dialog"),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = TwilightSurface),
            border = BorderStroke(1.5.dp, TwilightBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.app_logo_official),
                            contentDescription = "Habit Life official logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (isSignedIn) "My Google Account" else "Habit Life Access",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextWhite
                            )
                            Text(
                                text = if (isSignedIn) "Google Sign-In Active" else "Sign in with Google",
                                fontSize = 11.sp,
                                color = TextMutedLavender
                            )
                        }
                    }

                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = TextMutedLavender)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                AnimatedVisibility(visible = errorMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFEF4444).copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(imageVector = Icons.Default.ErrorOutline, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = errorMessage.orEmpty(),
                                fontSize = 12.sp,
                                color = Color(0xFFFCA5A5)
                            )
                        }
                    }
                }

                if (isSignedIn) {
                    val user = currentUser
                    val userEmail = user?.email?.ifBlank { null }
                        ?: savedSession.email.ifBlank { "No email associated" }
                    val userDisplayName = user?.displayName?.ifBlank { null }
                        ?: savedSession.displayName.ifBlank { null }
                        ?: userEmail.substringBefore("@").ifBlank { "Habit Life Explorer" }
                    val userUid = user?.uid ?: savedSession.uid

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = TwilightSurfaceElevated,
                        border = BorderStroke(1.dp, TwilightBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = LilacPrimary.copy(alpha = 0.2f),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(imageVector = Icons.Default.Person, contentDescription = null, tint = LilacPrimary)
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = userDisplayName,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextWhite
                                    )
                                    Text(
                                        text = userEmail,
                                        fontSize = 12.sp,
                                        color = TextMutedLavender
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = TwilightBorder)
                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = CircleShape,
                                        color = NeonEmerald.copy(alpha = 0.2f),
                                        modifier = Modifier.size(8.dp)
                                    ) {}
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Google Sync Active", fontSize = 11.sp, color = NeonEmerald)
                                }
                                Text("ID: ${userUid.take(8)}…", fontSize = 10.sp, color = TextMutedLavender)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Manage Payments Button on Profile Account Page
                    Button(
                        onClick = onOpenManagePayments,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("btn_manage_payments"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TwilightSurfaceElevated,
                            contentColor = TextWhite
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (subscriptionState.isPaidActive) NeonEmerald.copy(alpha = 0.5f) else LilacPrimary.copy(alpha = 0.45f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Payments,
                                    contentDescription = "Manage Payments",
                                    tint = if (subscriptionState.isPaidActive) NeonEmerald else LilacPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Manage Payments",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = TextWhite
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (subscriptionState.isPaidActive) {
                                    NeonEmerald.copy(alpha = 0.16f)
                                } else {
                                    LilacPrimary.copy(alpha = 0.18f)
                                }
                            ) {
                                Text(
                                    text = if (subscriptionState.isPaidActive) "Paid • Active" else "History",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (subscriptionState.isPaidActive) NeonEmerald else LilacLight,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Async App Update Checker Row
                    val updatePillText = when (appUpdateStatus) {
                        AppUpdateStatus.Idle -> "Check"
                        AppUpdateStatus.Checking -> "Checking..."
                        is AppUpdateStatus.UpToDate -> "Up to date v${appUpdateStatus.currentVersionName}"
                        is AppUpdateStatus.UpdateAvailable -> "Update Available"
                        is AppUpdateStatus.Downloading -> "${(appUpdateStatus.progressFraction * 100).toInt()}%"
                        is AppUpdateStatus.ReadyToInstall -> "Install Now"
                        is AppUpdateStatus.Error -> "Retry"
                    }
                    val isUpdateActionable = appUpdateStatus is AppUpdateStatus.UpdateAvailable ||
                        appUpdateStatus is AppUpdateStatus.ReadyToInstall

                    Button(
                        onClick = {
                            if (isUpdateActionable) onInstallUpdate() else onCheckForUpdates()
                        },
                        enabled = appUpdateStatus !is AppUpdateStatus.Checking,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("btn_check_app_updates"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TwilightSurfaceElevated,
                            contentColor = TextWhite
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isUpdateActionable) GlowSky.copy(alpha = 0.6f) else TwilightBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (appUpdateStatus is AppUpdateStatus.Checking) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = GlowSky,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.SystemUpdate,
                                        contentDescription = "Check App Updates",
                                        tint = if (isUpdateActionable) GlowSky else LilacPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isUpdateActionable) "App Update Available" else "App Updates",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = TextWhite
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isUpdateActionable) {
                                    GlowSky.copy(alpha = 0.18f)
                                } else {
                                    LilacPrimary.copy(alpha = 0.14f)
                                }
                            ) {
                                Text(
                                    text = updatePillText,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isUpdateActionable) GlowSky else LilacLight,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                FirebaseAuthService.signOut(context)
                                currentUser = FirebaseAuthService.currentUser
                                savedSession = AuthSessionManager.getSavedLoginSession(context)
                                onLoginSuccess("Guest", "", "Signed Out")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("btn_auth_sign_out"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextWhite),
                        border = BorderStroke(1.dp, TwilightBorder)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = LilacPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sign Out", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    TextButton(
                        onClick = { showDeleteAccountConfirm = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("btn_auth_delete_account")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.DeleteForever, contentDescription = null, tint = CoralWarning, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Delete Account & Data (Google Play Policy)", color = CoralWarning, fontSize = 11.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    TextButton(
                        onClick = { showPrivacyPolicy = true },
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .minimumInteractiveComponentSize()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.PrivacyTip, contentDescription = null, tint = TextMutedLavender, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Privacy Policy & Data Safety", color = TextMutedLavender, fontSize = 11.sp)
                        }
                    }
                } else {
                    Text(
                        text = "Sign in with your Google account to sync your habits, streaks, and 7-day free trial.",
                        fontSize = 12.sp,
                        color = TextMutedLavender,
                        lineHeight = 17.sp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            isLoading = true
                            errorMessage = null
                            scope.launch {
                                val result = FirebaseAuthService.signInWithGoogle(context, activity)
                                isLoading = false
                                when (result) {
                                    is AuthResult.Success -> {
                                        currentUser = result.user
                                        savedSession = AuthSessionManager.getSavedLoginSession(context)
                                        val resolvedEmail = result.user.email?.trim().orEmpty()
                                        val resolvedName = result.user.displayName?.ifBlank { null }
                                            ?: resolvedEmail.substringBefore("@").ifBlank { "Habit Explorer" }
                                        onLoginSuccess(resolvedName, resolvedEmail, "Google Sign-In")
                                        onDismiss()
                                    }
                                    is AuthResult.Error -> {
                                        errorMessage = result.message
                                    }
                                    AuthResult.Cancelled -> Unit
                                }
                            }
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF1F2937)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("btn_google_login_api")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color(0xFF4285F4), strokeWidth = 2.dp)
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFF4285F4),
                                    modifier = Modifier.size(20.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(text = "G", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black)
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Sign In with Google",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    TextButton(
                        onClick = {
                            onDismiss()
                            onOpenCreateAccount()
                        },
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = "New user? Create account & start 7-day trial →",
                            color = LilacLight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Text(
                        text = "Authentication & cloud sync powered by Google & Firebase.",
                        fontSize = 10.sp,
                        color = TextMutedLavender,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    TextButton(
                        onClick = { showPrivacyPolicy = true },
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .minimumInteractiveComponentSize()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.PrivacyTip, contentDescription = null, tint = TextMutedLavender, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Privacy Policy & Data Safety", color = TextMutedLavender, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}
