package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.data.local.RememberItem
import com.example.data.local.RememberItemsManager
import com.example.ui.theme.AmberUnderload
import com.example.ui.theme.CoralWarning
import com.example.ui.theme.LilacPrimary
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.TextMutedLavender
import com.example.ui.theme.TextWhite
import com.example.ui.theme.TwilightBorder
import com.example.ui.theme.TwilightSurface
import com.example.ui.theme.TwilightSurfaceElevated

@Composable
fun RememberItemsDialog(
    items: List<RememberItem>,
    isTwoMinuteNotifyEnabled: Boolean,
    onToggleTwoMinuteNotify: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onAddItem: (text: String, reminderEnabled: Boolean, reminderTime: String?) -> Unit,
    onToggleItemDone: (id: String) -> Unit,
    onUpdateItemReminder: (id: String, enabled: Boolean, reminderTime: String?) -> Unit,
    onDeleteItem: (id: String) -> Unit
) {
    val context = LocalContext.current
    var itemInput by remember { mutableStateOf("") }
    var newNotifyEnabled by remember { mutableStateOf(false) }
    var newNotifyTime by remember { mutableStateOf(RememberItemsManager.defaultCustomTimeFromNow(30)) }
    var showNewTimePicker by remember { mutableStateOf(false) }
    var editingReminderItem by remember { mutableStateOf<RememberItem?>(null) }
    var notificationPermissionDenied by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationPermissionDenied = !granted
    }

    val ensureNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            notificationPermissionDenied = !granted
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = TwilightSurface),
            border = BorderStroke(1.5.dp, AmberUnderload.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("remember_items_dialog")
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Remind & Remember Items",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextWhite
                        )
                        Text(
                            text = "Save items and set a custom notification time",
                            fontSize = 11.sp,
                            color = TextMutedLavender
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Remind Items Dialog",
                            tint = TextMutedLavender
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Notify Every 2 Minutes (Before Leaving House) Option
                val pendingBeforeLeavingCount = remember(items) { items.count { !it.isDone } }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isTwoMinuteNotifyEnabled) {
                        NeonEmerald.copy(alpha = 0.14f)
                    } else {
                        TwilightSurfaceElevated
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isTwoMinuteNotifyEnabled) NeonEmerald.copy(alpha = 0.7f) else TwilightBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (isTwoMinuteNotifyEnabled) {
                                    Icons.Default.NotificationsActive
                                } else {
                                    Icons.Default.NotificationsNone
                                },
                                contentDescription = null,
                                tint = if (isTwoMinuteNotifyEnabled) NeonEmerald else AmberUnderload,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Notify Every 2 Minutes",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextWhite
                                )
                                Text(
                                    text = when {
                                        isTwoMinuteNotifyEnabled && pendingBeforeLeavingCount > 0 ->
                                            "Pushing $pendingBeforeLeavingCount item(s) every 2 min before leaving house"
                                        isTwoMinuteNotifyEnabled ->
                                            "Active • All items checked off for leaving house"
                                        else ->
                                            "Push each item before leaving the house"
                                    },
                                    fontSize = 10.sp,
                                    color = if (isTwoMinuteNotifyEnabled) NeonEmerald else TextMutedLavender
                                )
                            }
                        }
                        Switch(
                            checked = isTwoMinuteNotifyEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    ensureNotificationPermission()
                                }
                                onToggleTwoMinuteNotify(enabled)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF062619),
                                checkedTrackColor = NeonEmerald
                            ),
                            modifier = Modifier.testTag("switch_remember_two_min_notify")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Input Field
                OutlinedTextField(
                    value = itemInput,
                    onValueChange = { itemInput = it },
                    placeholder = {
                        Text(
                            text = "Add item to remember (e.g. Take meds, Keys)...",
                            fontSize = 12.sp,
                            color = TextMutedLavender
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("remember_item_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Custom Notification Time Toggle & Picker for new item
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = TwilightSurfaceElevated,
                    border = BorderStroke(
                        1.dp,
                        if (newNotifyEnabled) AmberUnderload.copy(alpha = 0.65f) else TwilightBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (newNotifyEnabled) {
                                        Icons.Default.NotificationsActive
                                    } else {
                                        Icons.Default.NotificationsNone
                                    },
                                    contentDescription = null,
                                    tint = if (newNotifyEnabled) AmberUnderload else TextMutedLavender,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Custom Time Notification",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextWhite
                                    )
                                    Text(
                                        text = if (newNotifyEnabled) {
                                            "Notify at ${RememberItemsManager.formatTimeDisplay(newNotifyTime)}"
                                        } else {
                                            "Optional alert at a custom time"
                                        },
                                        fontSize = 11.sp,
                                        color = if (newNotifyEnabled) AmberUnderload else TextMutedLavender
                                    )
                                }
                            }
                            Switch(
                                checked = newNotifyEnabled,
                                onCheckedChange = { enabled ->
                                    newNotifyEnabled = enabled
                                    if (enabled) {
                                        ensureNotificationPermission()
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFF231600),
                                    checkedTrackColor = AmberUnderload
                                ),
                                modifier = Modifier.testTag("switch_new_remember_notify")
                            )
                        }

                        AnimatedVisibility(visible = newNotifyEnabled) {
                            Column(modifier = Modifier.padding(top = 8.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = { showNewTimePicker = true },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, AmberUnderload),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("btn_pick_new_remember_time")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AccessTime,
                                            contentDescription = "Choose custom notification time",
                                            tint = AmberUnderload,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = RememberItemsManager.formatTimeDisplay(newNotifyTime),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextWhite
                                        )
                                    }
                                    listOf(15 to "+15m", 30 to "+30m", 60 to "+1h").forEach { (mins, label) ->
                                        FilterChip(
                                            selected = false,
                                            onClick = {
                                                newNotifyTime = RememberItemsManager.defaultCustomTimeFromNow(mins)
                                            },
                                            label = { Text(label, fontSize = 11.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                containerColor = TwilightSurface,
                                                labelColor = TextMutedLavender
                                            ),
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        )
                                    }
                                }
                                if (notificationPermissionDenied) {
                                    Text(
                                        text = "Enable notification permission in Android settings so alerts can appear.",
                                        fontSize = 10.sp,
                                        color = CoralWarning,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = {
                        if (itemInput.isNotBlank()) {
                            if (newNotifyEnabled) {
                                ensureNotificationPermission()
                            }
                            onAddItem(
                                itemInput,
                                newNotifyEnabled,
                                if (newNotifyEnabled) newNotifyTime else null
                            )
                            itemInput = ""
                            newNotifyEnabled = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AmberUnderload),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("btn_add_remember_item")
                ) {
                    Text(
                        text = if (newNotifyEnabled) {
                            "Add & Set Notification (${RememberItemsManager.formatTimeDisplay(newNotifyTime)})"
                        } else {
                            "Add to Remind List"
                        },
                        color = Color(0xFF231600),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (items.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = TwilightSurfaceElevated,
                        border = BorderStroke(1.dp, TwilightBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bookmark,
                                contentDescription = null,
                                tint = AmberUnderload,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Your Remind Items List is empty. Add items above and toggle Custom Time Notification to schedule an alert.",
                                fontSize = 12.sp,
                                color = TextMutedLavender
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(items, key = { it.id }) { item ->
                            val hasActiveNotification = item.reminderEnabled && !item.isDone && !item.reminderTime.isNullOrBlank()
                            Surface(
                                onClick = { onToggleItemDone(item.id) },
                                shape = RoundedCornerShape(14.dp),
                                color = TwilightSurfaceElevated,
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        item.isDone -> NeonEmerald.copy(alpha = 0.45f)
                                        hasActiveNotification -> AmberUnderload.copy(alpha = 0.55f)
                                        else -> TwilightBorder
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("remember_item_row_${item.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = if (item.isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                            contentDescription = if (item.isDone) "Remembered" else "Mark done",
                                            tint = if (item.isDone) NeonEmerald else AmberUnderload,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.text,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = if (item.isDone) TextMutedLavender else TextWhite,
                                                textDecoration = if (item.isDone) TextDecoration.LineThrough else TextDecoration.None,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (!item.reminderTime.isNullOrBlank()) {
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = Icons.Default.AccessTime,
                                                        contentDescription = null,
                                                        tint = if (hasActiveNotification) AmberUnderload else TextMutedLavender,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = if (hasActiveNotification) {
                                                            "Notification at ${RememberItemsManager.formatTimeDisplay(item.reminderTime)}"
                                                        } else if (item.isDone) {
                                                            "Completed • Notification cleared"
                                                        } else {
                                                            "Notification paused (${RememberItemsManager.formatTimeDisplay(item.reminderTime)})"
                                                        },
                                                        fontSize = 10.sp,
                                                        color = if (hasActiveNotification) AmberUnderload else TextMutedLavender
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                ensureNotificationPermission()
                                                editingReminderItem = item
                                            },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("btn_remember_item_notify_${item.id}")
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = if (hasActiveNotification) {
                                                    AmberUnderload.copy(alpha = 0.22f)
                                                } else {
                                                    Color.Transparent
                                                },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = if (hasActiveNotification) {
                                                            Icons.Default.NotificationsActive
                                                        } else {
                                                            Icons.Default.NotificationsNone
                                                        },
                                                        contentDescription = "Set notification time for ${item.text}",
                                                        tint = if (hasActiveNotification) AmberUnderload else TextMutedLavender,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                        IconButton(
                                            onClick = { onDeleteItem(item.id) },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("delete_remember_item_${item.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Delete ${item.text}",
                                                tint = CoralWarning.copy(alpha = 0.85f),
                                                modifier = Modifier.size(18.dp)
                                            )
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

    if (showNewTimePicker) {
        val (initHour, initMinute) = RememberItemsManager.parseTimePair(newNotifyTime) ?: (9 to 0)
        CustomReminderTimePickerDialog(
            title = "Set Notification Time",
            initialHour = initHour,
            initialMinute = initMinute,
            onDismiss = { showNewTimePicker = false },
            onConfirm = { hour, minute ->
                newNotifyTime = RememberItemsManager.normalizeTimeString(hour, minute)
                newNotifyEnabled = true
                showNewTimePicker = false
            }
        )
    }

    editingReminderItem?.let { item ->
        val defaultPair = RememberItemsManager.parseTimePair(
            item.reminderTime ?: RememberItemsManager.defaultCustomTimeFromNow(30)
        ) ?: (9 to 0)
        EditRememberItemNotificationDialog(
            item = item,
            initialHour = defaultPair.first,
            initialMinute = defaultPair.second,
            onDismiss = { editingReminderItem = null },
            onSave = { enabled, timeString ->
                onUpdateItemReminder(item.id, enabled, timeString)
                editingReminderItem = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomReminderTimePickerDialog(
    title: String,
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit
) {
    val pickerState = rememberTimePickerState(
        initialHour = initialHour.coerceIn(0, 23),
        initialMinute = initialMinute.coerceIn(0, 59),
        is24Hour = false
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = TwilightSurface),
            border = BorderStroke(1.5.dp, AmberUnderload.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("custom_time_picker_dialog")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextWhite,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                TimePicker(
                    state = pickerState,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = TwilightSurfaceElevated,
                        selectorColor = AmberUnderload,
                        timeSelectorSelectedContainerColor = AmberUnderload.copy(alpha = 0.25f),
                        timeSelectorUnselectedContainerColor = TwilightSurfaceElevated,
                        timeSelectorSelectedContentColor = TextWhite,
                        timeSelectorUnselectedContentColor = TextMutedLavender,
                        clockDialSelectedContentColor = Color(0xFF231600),
                        clockDialUnselectedContentColor = TextWhite
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("Cancel", color = TextMutedLavender)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onConfirm(pickerState.hour, pickerState.minute) },
                        colors = ButtonDefaults.buttonColors(containerColor = AmberUnderload),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("btn_confirm_custom_time")
                    ) {
                        Text("Set Time", color = Color(0xFF231600), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditRememberItemNotificationDialog(
    item: RememberItem,
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onSave: (enabled: Boolean, timeString: String) -> Unit
) {
    var enabled by remember { mutableStateOf(item.reminderEnabled || item.reminderTime == null) }
    val pickerState = rememberTimePickerState(
        initialHour = initialHour.coerceIn(0, 23),
        initialMinute = initialMinute.coerceIn(0, 59),
        is24Hour = false
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = TwilightSurface),
            border = BorderStroke(1.5.dp, LilacPrimary.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("edit_remember_notification_dialog")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Item Notification",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextWhite
                        )
                        Text(
                            text = item.text,
                            fontSize = 12.sp,
                            color = AmberUnderload,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = { enabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF231600),
                            checkedTrackColor = AmberUnderload
                        ),
                        modifier = Modifier.testTag("switch_edit_remember_notify")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                TimePicker(
                    state = pickerState,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = TwilightSurfaceElevated,
                        selectorColor = AmberUnderload,
                        timeSelectorSelectedContainerColor = AmberUnderload.copy(alpha = 0.25f),
                        timeSelectorUnselectedContainerColor = TwilightSurfaceElevated,
                        timeSelectorSelectedContentColor = TextWhite,
                        timeSelectorUnselectedContentColor = TextMutedLavender,
                        clockDialSelectedContentColor = Color(0xFF231600),
                        clockDialUnselectedContentColor = TextWhite
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("Cancel", color = TextMutedLavender)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val timeStr = RememberItemsManager.normalizeTimeString(
                                pickerState.hour,
                                pickerState.minute
                            )
                            onSave(enabled, timeStr)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AmberUnderload),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("btn_save_item_notification")
                    ) {
                        Text(
                            text = if (enabled) "Save Notification" else "Turn Off",
                            color = Color(0xFF231600),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
