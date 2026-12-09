package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.auth.AuthResult
import com.example.auth.FirebaseAuthService
import com.example.subscription.TrialManager
import com.example.ui.components.PrivacyPolicyDialog
import com.example.ui.theme.LilacAccent
import com.example.ui.theme.LilacLight
import com.example.ui.theme.LilacPrimary
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.TextMutedLavender
import com.example.ui.theme.TextWhite
import com.example.ui.theme.TwilightBorder
import com.example.ui.theme.TwilightDark
import com.example.ui.theme.TwilightSurfaceElevated
import com.example.ui.viewmodel.AscendViewModel
import kotlinx.coroutines.launch

@Composable
fun CreateAccountScreen(
    viewModel: AscendViewModel,
    onBack: () -> Unit,
    onNavigateToLogin: () -> Unit,
    onAccountCreated: (name: String, email: String) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()

    var displayName by remember { mutableStateOf("") }
    var agreedToTerms by remember { mutableStateOf(true) }
    var startFreshList by remember { mutableStateOf(true) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showPrivacyPolicy by remember { mutableStateOf(false) }

    fun finishAccountCreation(uid: String, resolvedName: String, resolvedEmail: String, createdAtMs: Long?) {
        TrialManager.start7DayTrial(
            context = context,
            accountId = uid.ifBlank { resolvedEmail }.ifBlank { null },
            accountCreationTimestampMs = createdAtMs
        )
        viewModel.resetForNewUser(resolvedName, resolvedEmail, clearHabits = startFreshList)
        onAccountCreated(resolvedName, resolvedEmail)
    }

    if (showPrivacyPolicy) {
        PrivacyPolicyDialog(onDismiss = { showPrivacyPolicy = false })
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("create_account_screen"),
        color = TwilightDark
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .background(TwilightSurfaceElevated, CircleShape)
                        .testTag("btn_create_account_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = TextWhite,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.app_logo_official),
                        contentDescription = "Habit Life official logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Habit Life",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextWhite
                    )
                }

                TextButton(
                    onClick = onNavigateToLogin,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Log In", color = LilacLight, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Create Your Account",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = TextWhite
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Sign up with your Google account to sync habits across sessions and begin your 7-day free trial.",
                fontSize = 13.sp,
                color = TextMutedLavender,
                lineHeight = 19.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Automatic 7-Day Trial Badge Banner
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("banner_automatic_trial"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = TwilightSurfaceElevated),
                border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = NeonEmerald.copy(alpha = 0.2f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = null,
                                tint = NeonEmerald,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "7-Day Free Trial Starts Immediately",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonEmerald
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Countdown begins automatically on sign-up. R20/month on Day 7 for South Africans (all features included).",
                            fontSize = 11.sp,
                            color = TextMutedLavender,
                            lineHeight = 15.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            AnimatedVisibility(visible = errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFEF4444).copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = Color(0xFFEF4444),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = errorMessage.orEmpty(),
                            fontSize = 12.sp,
                            color = Color(0xFFFCA5A5),
                            lineHeight = 17.sp
                        )
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = TwilightSurfaceElevated),
                border = BorderStroke(1.dp, TwilightBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    // Optional Display Name customization before Google Sign-Up
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = {
                            displayName = it
                            errorMessage = null
                        },
                        label = { Text("Display Name (Optional)") },
                        placeholder = { Text("Uses your Google profile name if blank") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = LilacPrimary
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_account_name"),
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LilacPrimary,
                            unfocusedBorderColor = TwilightBorder,
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedLabelColor = LilacLight,
                            unfocusedLabelColor = TextMutedLavender
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Fresh List Option
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { startFreshList = !startFreshList }
                    ) {
                        Checkbox(
                            checked = startFreshList,
                            onCheckedChange = { startFreshList = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = LilacAccent,
                                uncheckedColor = TextMutedLavender
                            )
                        )
                        Text(
                            text = "Start with a fresh blank habit list",
                            fontSize = 12.sp,
                            color = TextWhite
                        )
                    }

                    // Terms & Privacy Policy
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = agreedToTerms,
                            onCheckedChange = { agreedToTerms = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = LilacAccent,
                                uncheckedColor = TextMutedLavender
                            )
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("I agree to the ", fontSize = 12.sp, color = TextMutedLavender)
                            Text(
                                text = "Privacy Policy & Terms",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = LilacLight,
                                modifier = Modifier.clickable { showPrivacyPolicy = true }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Google Sign-Up / Account Creation Button
                    Button(
                        onClick = {
                            if (!agreedToTerms) {
                                errorMessage = "Please agree to the Privacy Policy to proceed."
                                return@Button
                            }
                            isLoading = true
                            errorMessage = null
                            scope.launch {
                                val result = FirebaseAuthService.signInWithGoogle(
                                    context = context,
                                    activity = activity,
                                    preferredDisplayName = displayName.ifBlank { null }
                                )
                                isLoading = false
                                when (result) {
                                    is AuthResult.Success -> {
                                        val user = result.user
                                        val resolvedEmail = user.email?.trim().orEmpty()
                                        val resolvedName = displayName.trim().ifBlank {
                                            user.displayName?.ifBlank { null }
                                                ?: resolvedEmail.substringBefore("@").ifBlank { "Habit Explorer" }
                                        }
                                        finishAccountCreation(
                                            uid = user.uid,
                                            resolvedName = resolvedName,
                                            resolvedEmail = resolvedEmail,
                                            createdAtMs = user.metadata?.creationTimestamp
                                        )
                                    }
                                    is AuthResult.Error -> {
                                        errorMessage = result.message
                                    }
                                    AuthResult.Cancelled -> Unit
                                }
                            }
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF1F2937)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("btn_create_account_google")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color(0xFF4285F4),
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFF4285F4),
                                    modifier = Modifier.size(22.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "G",
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Continue with Google",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            TextButton(
                onClick = { showPrivacyPolicy = true },
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .minimumInteractiveComponentSize()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.PrivacyTip,
                        contentDescription = null,
                        tint = TextMutedLavender,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Privacy Policy & Data Safety",
                        color = TextMutedLavender,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
