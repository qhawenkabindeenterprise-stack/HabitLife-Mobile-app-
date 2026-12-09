package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.HabitCategory
import com.example.data.model.HabitEntity
import com.example.data.model.HabitType
import com.example.ui.theme.AmberUnderload
import com.example.ui.theme.EmeraldPrimary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditHabitDialog(
    initialHabit: HabitEntity? = null,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        description: String,
        type: HabitType,
        category: HabitCategory,
        reminderTime: String,
        dailyAllowance: Int,
        unit: String,
        replacement: String,
        triggerCue: String
    ) -> Unit
) {
    var habitType by remember { mutableStateOf(initialHabit?.type ?: HabitType.BAD) }
    var title by remember { mutableStateOf(initialHabit?.title ?: "") }
    var description by remember { mutableStateOf(initialHabit?.description ?: "") }
    var category by remember { mutableStateOf(initialHabit?.category ?: HabitCategory.PORN_ADULT) }
    var reminderTime by remember { mutableStateOf(initialHabit?.reminderTime ?: "09:00") }
    var dailyAllowance by remember { mutableIntStateOf(initialHabit?.currentDailyAllowance ?: 30) }
    var unit by remember { mutableStateOf(initialHabit?.underloadUnit ?: "mins") }
    var replacement by remember { mutableStateOf(initialHabit?.replacementHabit ?: "Take 10 deep breaths & drink cold water") }
    var triggerCue by remember { mutableStateOf(initialHabit?.triggerCue ?: "Fatigue & stress after working") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
                .testTag("add_habit_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (initialHabit == null) "New Habit Commitment" else "Edit Habit",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    TabRow(
                        selectedTabIndex = if (habitType == HabitType.BAD) 0 else 1,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                    Tab(
                        selected = habitType == HabitType.BAD,
                        onClick = {
                            habitType = HabitType.BAD
                            category = HabitCategory.PORN_ADULT
                        },
                        text = {
                            Text(
                                "Break Bad Habit\n(Progressive Underload)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (habitType == HabitType.BAD) AmberUnderload else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                    Tab(
                        selected = habitType == HabitType.GOOD,
                        onClick = {
                            habitType = HabitType.GOOD
                            category = HabitCategory.HEALTH
                        },
                        text = {
                            Text(
                                "Build Good Habit\n(Growth & Discipline)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (habitType == HabitType.GOOD) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                }
            }

                Spacer(modifier = Modifier.height(16.dp))

                // Title
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Habit Title") },
                    placeholder = {
                        Text(
                            if (habitType == HabitType.BAD) "e.g. Stop Doomscrolling, Quit Vaping, Zero Porn"
                            else "e.g. Morning Sunlight, 30m Training, Read 20 Pages"
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("habit_title_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Category Selection
                Text(
                    text = "Habit Category",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(6.dp))

                val availableCategories = if (habitType == HabitType.BAD) {
                    listOf(
                        HabitCategory.PORN_ADULT,
                        HabitCategory.SOCIAL_MEDIA,
                        HabitCategory.DRUGS_SUBSTANCE,
                        HabitCategory.JUNK_FOOD,
                        HabitCategory.GAMING,
                        HabitCategory.PROCRASTINATION,
                        HabitCategory.OVERSLEEPING
                    )
                } else {
                    listOf(
                        HabitCategory.HEALTH,
                        HabitCategory.FITNESS,
                        HabitCategory.MINDFULNESS,
                        HabitCategory.PRODUCTIVITY
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    availableCategories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.displayName.split(" ")[0], fontSize = 11.sp) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Description
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Strategy & Why this matters") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                // Progressive Underload Specific fields
                if (habitType == HabitType.BAD) {
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Progressive Underload Starting Quota",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AmberUnderload
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = dailyAllowance.toString(),
                            onValueChange = { dailyAllowance = it.toIntOrNull() ?: 0 },
                            label = { Text("Daily Quota") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = unit,
                            onValueChange = { unit = it },
                            label = { Text("Unit") },
                            placeholder = { Text("mins / uses / snacks") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = triggerCue,
                        onValueChange = { triggerCue = it },
                        label = { Text("Identified Trigger Cue") },
                        placeholder = { Text("e.g. Stress, fatigue in bed, transitions") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = replacement,
                        onValueChange = { replacement = it },
                        label = { Text("Healthy Replacement Habit Anchor") },
                        placeholder = { Text("e.g. 10 deep breaths + cold face splash") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Reminder Time
                OutlinedTextField(
                    value = reminderTime,
                    onValueChange = { reminderTime = it },
                    label = { Text("Daily Reminder Time (HH:mm)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onSave(
                                title.trim(),
                                description.trim(),
                                habitType,
                                category,
                                reminderTime.trim(),
                                dailyAllowance,
                                unit.trim(),
                                replacement.trim(),
                                triggerCue.trim()
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("submit_habit_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (habitType == HabitType.BAD) AmberUnderload else EmeraldPrimary,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = if (initialHabit == null) "Commit to Habit" else "Save Changes",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}
