package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberUnderload
import com.example.ui.theme.GlowSky
import com.example.ui.theme.LilacAccent
import com.example.ui.theme.LilacLight
import com.example.ui.theme.LilacPrimary
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.TextMutedLavender
import com.example.ui.theme.TextWhite
import com.example.ui.theme.TwilightBorder
import com.example.ui.theme.TwilightDark
import com.example.ui.theme.TwilightSurface
import com.example.ui.theme.TwilightSurfaceElevated

enum class RoutineSetupStep {
    NONE,
    CATEGORIES,
    OCCUPATION,
    FITNESS,
    LIFE_REMINDERS,
    LIFE_HUB
}

private data class CategoryOption(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
)

@Composable
private fun SetupTopHeader(
    stepNumber: Int,
    totalSteps: Int,
    title: String,
    subtitle: String,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("setup_back_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = TextWhite
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = TwilightSurfaceElevated,
                border = BorderStroke(1.dp, TwilightBorder)
            ) {
                Text(
                    text = "Step $stepNumber of $totalSteps",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = LilacLight,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LinearProgressIndicator(
            progress = { stepNumber.toFloat() / totalSteps.toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = LilacPrimary,
            trackColor = TwilightSurfaceElevated
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = title,
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            color = TextWhite
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            fontSize = 13.sp,
            color = TextMutedLavender,
            lineHeight = 18.sp
        )
    }
}

/**
 * Step 1: Categories Landing Page (Work, Fitness, Life, Goals, Chores, Habits)
 */
@Composable
fun CategoriesLandingScreen(
    initialSelected: Set<String>,
    onBack: () -> Unit,
    onContinueToOccupation: (Set<String>) -> Unit
) {
    BackHandler { onBack() }

    val categories = remember {
        listOf(
            CategoryOption("Work", "Work", "Work tasks, career focus & deadlines", Icons.Default.Work, GlowSky),
            CategoryOption("Fitness", "Fitness", "Jogging, gym, cardio & home workouts", Icons.Default.FitnessCenter, NeonEmerald),
            CategoryOption("Life", "Life", "Daily essentials, errands, groceries & payments", Icons.Default.Favorite, LilacPrimary),
            CategoryOption("Goals", "Goals", "Long-term milestones & personal targets", Icons.Default.Flag, AmberUnderload),
            CategoryOption("Chores", "Chores", "Cleaning, laundry, dishes & home upkeep", Icons.Default.CleaningServices, LilacLight),
            CategoryOption("Habits", "Habits", "Daily rituals & underload discipline", Icons.Default.SelfImprovement, NeonEmerald)
        )
    }

    var selectedCategories by remember {
        mutableStateOf(
            if (initialSelected.isNotEmpty()) initialSelected else setOf("Work", "Fitness", "Life")
        )
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("categories_landing_page"),
        color = TwilightDark
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            SetupTopHeader(
                stepNumber = 1,
                totalSteps = 5,
                title = "Choose Your Categories",
                subtitle = "Select the focus areas for your routine, then customize your occupation, fitness, and daily life reminders.",
                onBack = onBack
            )

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(categories, key = { it.id }) { cat ->
                    val isSelected = cat.id in selectedCategories
                    Card(
                        onClick = {
                            selectedCategories = if (isSelected) {
                                selectedCategories - cat.id
                            } else {
                                selectedCategories + cat.id
                            }
                        },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) TwilightSurfaceElevated else TwilightSurface
                        ),
                        border = BorderStroke(
                            1.3.dp,
                            if (isSelected) cat.accent else TwilightBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("category_card_${cat.id.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = cat.accent.copy(alpha = 0.16f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = cat.icon,
                                        contentDescription = cat.title,
                                        tint = cat.accent,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cat.title,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextWhite
                                )
                                Text(
                                    text = cat.subtitle,
                                    fontSize = 11.sp,
                                    color = TextMutedLavender
                                )
                            }

                            Icon(
                                imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                contentDescription = if (isSelected) "Selected" else "Not selected",
                                tint = if (isSelected) cat.accent else TextMutedLavender.copy(alpha = 0.5f),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            Button(
                onClick = { onContinueToOccupation(selectedCategories) },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = LilacAccent, contentColor = TextWhite),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("btn_categories_continue")
            ) {
                Text("Continue to Occupation", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(8.dp))
                Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/**
 * Step 2: Occupation Landing Page with text input & suggested options
 * (Doctor, Accountant, CEO, Small Business Owner, Musician, Driver, Politics, Law, and Other)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OccupationLandingScreen(
    initialOccupation: String,
    onBack: () -> Unit,
    onContinueToFitness: (String) -> Unit
) {
    BackHandler { onBack() }

    val suggestedOccupations = remember {
        listOf(
            "Doctor",
            "Accountant",
            "CEO",
            "Small Business Owner",
            "Musician",
            "Driver",
            "Politics",
            "Law",
            "Other"
        )
    }

    var selectedOption by remember {
        mutableStateOf(
            when {
                initialOccupation.isBlank() -> ""
                initialOccupation in suggestedOccupations -> initialOccupation
                else -> "Other"
            }
        )
    }
    var occupationText by remember { mutableStateOf(initialOccupation) }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("occupation_landing_page"),
        color = TwilightDark
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            SetupTopHeader(
                stepNumber = 2,
                totalSteps = 5,
                title = "Your Occupation",
                subtitle = "Select what you do or type your occupation below to tailor your daily work tasks.",
                onBack = onBack
            )

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = occupationText,
                        onValueChange = { value ->
                            occupationText = value
                            if (value !in suggestedOccupations) {
                                selectedOption = if (value.isNotBlank()) "Other" else ""
                            } else {
                                selectedOption = value
                            }
                        },
                        label = { Text("Enter your occupation") },
                        placeholder = { Text("Type occupation (e.g. Software Engineer, Nurse, Teacher)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GlowSky,
                            unfocusedBorderColor = TwilightBorder,
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedLabelColor = GlowSky,
                            unfocusedLabelColor = TextMutedLavender
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("occupation_text_input")
                    )
                }

                item {
                    Text(
                        text = "Suggested Occupations",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = LilacLight
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        suggestedOccupations.forEach { option ->
                            val isSelected = selectedOption == option
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedOption = option
                                    if (option == "Other") {
                                        if (occupationText in suggestedOccupations) {
                                            occupationText = ""
                                        }
                                    } else {
                                        occupationText = option
                                    }
                                },
                                label = {
                                    Text(
                                        text = option,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = TwilightSurface,
                                    labelColor = TextWhite,
                                    selectedContainerColor = GlowSky.copy(alpha = 0.22f),
                                    selectedLabelColor = GlowSky
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = TwilightBorder,
                                    selectedBorderColor = GlowSky
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("occupation_chip_${option.lowercase().replace(" ", "_")}")
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val resolved = occupationText.trim().ifBlank {
                        if (selectedOption != "Other") selectedOption else ""
                    }
                    onContinueToFitness(resolved)
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = LilacAccent, contentColor = TextWhite),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("btn_occupation_continue")
            ) {
                Text("Continue to Fitness List", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(8.dp))
                Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/**
 * Step 3: Fitness List Landing Page
 * Suggested items: Jogging, Gym, Home Exercises, Cardio + Other text input
 */
@Composable
fun FitnessLandingScreen(
    onBack: () -> Unit,
    onContinueToLifeReminders: (List<String>) -> Unit
) {
    BackHandler { onBack() }

    val fitnessOptions = remember {
        mutableStateListOf("Jogging", "Gym", "Home Exercises", "Cardio")
    }
    var selectedItems by remember { mutableStateOf(setOf("Jogging")) }
    var isOtherSelected by remember { mutableStateOf(false) }
    var customFitnessInput by remember { mutableStateOf("") }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("fitness_landing_page"),
        color = TwilightDark
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            SetupTopHeader(
                stepNumber = 3,
                totalSteps = 5,
                title = "Fitness List",
                subtitle = "Choose your fitness activities or add another custom routine item.",
                onBack = onBack
            )

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(fitnessOptions, key = { it }) { item ->
                    val checked = item in selectedItems
                    SelectableChecklistCard(
                        title = item,
                        subtitle = "Track daily fitness workout",
                        checked = checked,
                        accent = NeonEmerald,
                        onToggle = {
                            selectedItems = if (checked) selectedItems - item else selectedItems + item
                        },
                        testTag = "fitness_option_${item.lowercase().replace(" ", "_")}"
                    )
                }

                item {
                    SelectableChecklistCard(
                        title = "Other",
                        subtitle = "Add your own fitness activity",
                        checked = isOtherSelected,
                        accent = GlowSky,
                        onToggle = { isOtherSelected = !isOtherSelected },
                        testTag = "fitness_option_other"
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customFitnessInput,
                            onValueChange = {
                                customFitnessInput = it
                                if (it.isNotBlank()) isOtherSelected = true
                            },
                            label = { Text("Add other fitness item") },
                            placeholder = { Text("e.g. Swimming, Cycling, Yoga") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonEmerald,
                                unfocusedBorderColor = TwilightBorder,
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite,
                                focusedLabelColor = NeonEmerald,
                                unfocusedLabelColor = TextMutedLavender
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("fitness_other_input")
                        )

                        Button(
                            onClick = {
                                val trimmed = customFitnessInput.trim()
                                if (trimmed.isNotBlank()) {
                                    if (fitnessOptions.none { it.equals(trimmed, ignoreCase = true) }) {
                                        fitnessOptions.add(trimmed)
                                    }
                                    selectedItems = selectedItems + trimmed
                                    customFitnessInput = ""
                                    isOtherSelected = false
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = TwilightDark),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("btn_add_fitness_other")
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = "Add fitness item")
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val result = selectedItems.toMutableList()
                    val pendingCustom = customFitnessInput.trim()
                    if (pendingCustom.isNotBlank() && result.none { it.equals(pendingCustom, ignoreCase = true) }) {
                        result.add(pendingCustom)
                    }
                    onContinueToLifeReminders(result)
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = LilacAccent, contentColor = TextWhite),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("btn_fitness_continue")
            ) {
                Text("Continue to Life Reminders", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(8.dp))
                Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/**
 * Step 4: Daily Life Reminders Checklist Page
 * (Brush your teeth, Comb your hair, Get your children ready, Make lunch, Take your house keys,
 * Lock the house, Take your charger, Your wallet, Charge your phone, Cook tonight, Wash dishes,
 * Iron clothes, Cleaning day, Car wash, Hang your clothes, Washing machine, and Other)
 */
@Composable
fun LifeRemindersLandingScreen(
    onBack: () -> Unit,
    onCompleteToLifeHub: (List<String>) -> Unit
) {
    BackHandler { onBack() }

    val reminderOptions = remember {
        mutableStateListOf(
            "Brush your teeth",
            "Comb your hair",
            "Get your children ready",
            "Make lunch",
            "Take your house keys",
            "Lock the house",
            "Take your charger",
            "Your wallet",
            "Charge your phone",
            "Cook tonight",
            "Wash dishes",
            "Iron clothes",
            "Cleaning day",
            "Car wash",
            "Hang your clothes",
            "Washing machine"
        )
    }

    var selectedReminders by remember {
        mutableStateOf(setOf("Brush your teeth", "Take your house keys", "Lock the house", "Your wallet"))
    }
    var isOtherSelected by remember { mutableStateOf(false) }
    var customReminderInput by remember { mutableStateOf("") }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("life_reminders_landing_page"),
        color = TwilightDark
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            SetupTopHeader(
                stepNumber = 4,
                totalSteps = 5,
                title = "Daily Life Reminders",
                subtitle = "Select the everyday essentials you want to be reminded of, or add any custom items.",
                onBack = onBack
            )

            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(reminderOptions, key = { it }) { item ->
                    val checked = item in selectedReminders
                    SelectableChecklistCard(
                        title = item,
                        subtitle = "Daily checklist reminder",
                        checked = checked,
                        accent = LilacPrimary,
                        onToggle = {
                            selectedReminders = if (checked) selectedReminders - item else selectedReminders + item
                        },
                        testTag = "life_reminder_${item.lowercase().replace(" ", "_")}"
                    )
                }

                item {
                    SelectableChecklistCard(
                        title = "Other",
                        subtitle = "Add your own daily reminder",
                        checked = isOtherSelected,
                        accent = GlowSky,
                        onToggle = { isOtherSelected = !isOtherSelected },
                        testTag = "life_reminder_other"
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customReminderInput,
                            onValueChange = {
                                customReminderInput = it
                                if (it.isNotBlank()) isOtherSelected = true
                            },
                            label = { Text("Add other reminder") },
                            placeholder = { Text("e.g. Feed pets, Take umbrella") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = LilacPrimary,
                                unfocusedBorderColor = TwilightBorder,
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite,
                                focusedLabelColor = LilacPrimary,
                                unfocusedLabelColor = TextMutedLavender
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("life_reminder_other_input")
                        )

                        Button(
                            onClick = {
                                val trimmed = customReminderInput.trim()
                                if (trimmed.isNotBlank()) {
                                    if (reminderOptions.none { it.equals(trimmed, ignoreCase = true) }) {
                                        reminderOptions.add(trimmed)
                                    }
                                    selectedReminders = selectedReminders + trimmed
                                    customReminderInput = ""
                                    isOtherSelected = false
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = LilacPrimary, contentColor = TwilightDark),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("btn_add_life_reminder_other")
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = "Add reminder")
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val result = selectedReminders.toMutableList()
                    val pendingCustom = customReminderInput.trim()
                    if (pendingCustom.isNotBlank() && result.none { it.equals(pendingCustom, ignoreCase = true) }) {
                        result.add(pendingCustom)
                    }
                    onCompleteToLifeHub(result)
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = TwilightDark),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("btn_life_reminders_complete")
            ) {
                Text("Complete & Go to Life Page", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(modifier = Modifier.width(8.dp))
                Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/**
 * Step 5: Life Landing Page (shown after completing Life Reminders)
 * Suggested items: Grocery Shopping, Payments, Events, Medication, Applications + custom Other
 */
@Composable
fun LifeLandingScreen(
    onBack: () -> Unit,
    onFinishToHome: (List<String>) -> Unit
) {
    BackHandler { onBack() }

    val suggestedLifeItems = remember {
        mutableStateListOf(
            "Grocery Shopping" to Icons.Default.LocalGroceryStore,
            "Payments" to Icons.Default.Payments,
            "Events" to Icons.Default.CalendarMonth,
            "Medication" to Icons.Default.Medication,
            "Applications" to Icons.Default.Description
        )
    }

    var selectedLifeItems by remember {
        mutableStateOf(setOf("Grocery Shopping", "Payments", "Medication"))
    }
    var customLifeInput by remember { mutableStateOf("") }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("life_landing_page"),
        color = TwilightDark
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            SetupTopHeader(
                stepNumber = 5,
                totalSteps = 5,
                title = "Life Organizer",
                subtitle = "Reminders saved! Now select key life responsibilities to track alongside your daily habits.",
                onBack = onBack
            )

            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = NeonEmerald.copy(alpha = 0.12f)),
                        border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.38f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = NeonEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Daily reminders added! Pick life items below to keep errands & milestones on track.",
                                fontSize = 12.sp,
                                color = TextWhite
                            )
                        }
                    }
                }

                items(suggestedLifeItems, key = { it.first }) { (title, icon) ->
                    val isSelected = title in selectedLifeItems
                    Card(
                        onClick = {
                            selectedLifeItems = if (isSelected) selectedLifeItems - title else selectedLifeItems + title
                        },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) TwilightSurfaceElevated else TwilightSurface
                        ),
                        border = BorderStroke(1.2.dp, if (isSelected) GlowSky else TwilightBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("life_hub_item_${title.lowercase().replace(" ", "_")}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = GlowSky.copy(alpha = 0.16f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = title,
                                        tint = GlowSky,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextWhite
                                )
                                Text(
                                    text = "Life task & reminder",
                                    fontSize = 11.sp,
                                    color = TextMutedLavender
                                )
                            }

                            Icon(
                                imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                contentDescription = if (isSelected) "Selected" else "Not selected",
                                tint = if (isSelected) GlowSky else TextMutedLavender.copy(alpha = 0.5f),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customLifeInput,
                            onValueChange = { customLifeInput = it },
                            label = { Text("Add another life item") },
                            placeholder = { Text("e.g. Doctor appointment, Renewals") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = GlowSky,
                                unfocusedBorderColor = TwilightBorder,
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite,
                                focusedLabelColor = GlowSky,
                                unfocusedLabelColor = TextMutedLavender
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("life_hub_other_input")
                        )

                        Button(
                            onClick = {
                                val trimmed = customLifeInput.trim()
                                if (trimmed.isNotBlank()) {
                                    if (suggestedLifeItems.none { it.first.equals(trimmed, ignoreCase = true) }) {
                                        suggestedLifeItems.add(trimmed to Icons.Default.AutoAwesome)
                                    }
                                    selectedLifeItems = selectedLifeItems + trimmed
                                    customLifeInput = ""
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = GlowSky, contentColor = TwilightDark),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("btn_add_life_hub_other")
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = "Add life item")
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val result = selectedLifeItems.toMutableList()
                    val pendingCustom = customLifeInput.trim()
                    if (pendingCustom.isNotBlank() && result.none { it.equals(pendingCustom, ignoreCase = true) }) {
                        result.add(pendingCustom)
                    }
                    onFinishToHome(result)
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = LilacAccent, contentColor = TextWhite),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("btn_life_hub_finish")
            ) {
                Text("Save Life Tasks & Go Home", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SelectableChecklistCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onToggle: () -> Unit,
    testTag: String
) {
    Card(
        onClick = onToggle,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (checked) TwilightSurfaceElevated else TwilightSurface
        ),
        border = BorderStroke(1.1.dp, if (checked) accent else TwilightBorder),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (checked) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                contentDescription = if (checked) "$title selected" else "$title not selected",
                tint = if (checked) accent else TextMutedLavender.copy(alpha = 0.55f),
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
                    color = TextWhite
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = TextMutedLavender
                )
            }
        }
    }
}
