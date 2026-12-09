package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.LilacAccent
import com.example.ui.theme.LilacPrimary
import com.example.ui.theme.TextMutedLavender
import com.example.ui.theme.TextWhite
import com.example.ui.theme.TwilightBorder
import com.example.ui.theme.TwilightSurface
import com.example.ui.theme.TwilightSurfaceElevated

@Composable
fun PrivacyPolicyDialog(
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
                .testTag("privacy_policy_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = TwilightSurface),
            border = BorderStroke(1.5.dp, TwilightBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = LilacAccent.copy(alpha = 0.25f),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PrivacyTip,
                                contentDescription = null,
                                tint = LilacPrimary,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Privacy & Data Safety",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextWhite
                            )
                            Text(
                                text = "Habit Life Policy & Compliance",
                                fontSize = 11.sp,
                                color = TextMutedLavender
                            )
                        }
                    }

                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = TextMutedLavender)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = TwilightBorder)
                Spacer(modifier = Modifier.height(12.dp))

                // Scrollable content
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    PolicySection(
                        title = "1. Information We Collect",
                        body = "Habit Life collects basic account information (email address and display name) when you create an account or sign in with Google. We collect your habit commitments, streak logs, urge reflections, and timer sessions to calculate your progress and provide streak continuity."
                    )

                    PolicySection(
                        title = "2. How We Store & Protect Your Data",
                        body = "Your account credentials and habits are stored using end-to-end security provided by Google Firebase Authentication and Google Cloud Firestore. Local caching uses an encrypted on-device SQLite database. We do not sell your personal data or habits to third parties."
                    )

                    PolicySection(
                        title = "3. Third-Party Services",
                        body = "We use industry-standard infrastructure:\n• Google Firebase (Authentication & Cloud Firestore)\n• Google Play Billing Services\n• Optional secure subscription checkouts"
                    )

                    PolicySection(
                        title = "4. Your Rights & Account Deletion",
                        body = "In accordance with Google Play Developer Program policies and privacy regulations (GDPR & CCPA), you have the right to request deletion of your account and all associated cloud data at any time directly in the app settings using the 'Delete Account & Data' button."
                    )

                    PolicySection(
                        title = "5. Contact & Support",
                        body = "If you have questions about Habit Life's data privacy, contact our support team at support@habitlife.app."
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    androidx.compose.material3.OutlinedButton(
                        onClick = {
                            try {
                                val browserIntent = android.content.Intent(
                                    android.content.Intent.ACTION_VIEW,
                                    android.net.Uri.parse("https://habitlife.app/privacy-policy")
                                )
                                context.startActivity(browserIntent)
                            } catch (_: Exception) {}
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, TwilightBorder)
                    ) {
                        Text("Web Link", fontSize = 12.sp, color = TextWhite)
                    }

                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LilacAccent,
                            contentColor = TextWhite
                        )
                    ) {
                        Text("Close", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun PolicySection(title: String, body: String) {
    Column(modifier = Modifier.padding(bottom = 12.dp)) {
        Text(
            text = title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = LilacPrimary
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = body,
            fontSize = 11.sp,
            color = TextMutedLavender,
            lineHeight = 16.sp
        )
    }
}
