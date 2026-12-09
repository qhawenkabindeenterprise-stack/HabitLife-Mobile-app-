package com.example.data.db

import androidx.room.withTransaction
import com.example.data.model.AppBlockerConfigEntity
import com.example.data.model.HabitCategory
import com.example.data.model.HabitEntity
import com.example.data.model.HabitType
import com.example.data.model.ScienceStoryEntity
import com.example.data.model.TestimonialEntity
import com.example.data.model.UserProfileEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object DatabaseInitializer {

    suspend fun populateInitialDataIfEmpty(database: AscendDatabase) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val habitDao = database.habitDao()
        val userDao = database.userDao()
        val blockerDao = database.appBlockerDao()
        val communityDao = database.communityDao()
        val scienceDao = database.scienceDao()

        // 1. User Profile
        if (userDao.getUserProfileOnce() == null) {
            userDao.insertOrUpdateProfile(
                UserProfileEntity(
                    id = 1,
                    xp = 0,
                    level = 1,
                    levelTitle = "Habit Explorer",
                    disciplineCoins = 10,
                    cleanDaysTotal = 0,
                    urgesDefeated = 0,
                    totalCheckIns = 0,
                    userInviteCode = "HABITLIFE-7X9K2",
                    notificationsActive = true
                )
            )
        }

        // 2. Habits (Good & Bad with Progressive Underload)
        if (habitDao.getHabitCount() == 0) {
            val initialHabits = listOf(
                // Bad Habit: Porn & Adult Content Addiction (Progressive Underload)
                HabitEntity(
                    title = "Overcome Adult Content & Porn",
                    description = "Stage 2: Restrict triggers. Private DNS filter active, no bedroom phone, zero tolerance browsing windows.",
                    type = HabitType.BAD,
                    category = HabitCategory.PORN_ADULT,
                    streak = 9,
                    bestStreak = 14,
                    reminderTime = "22:00",
                    underloadStage = 2,
                    currentDailyAllowance = 0,
                    targetDailyAllowance = 0,
                    underloadUnit = "exposures",
                    reductionPercent = 60,
                    nextPhaseUnlockedAtDays = 14,
                    daysInCurrentPhase = 9,
                    replacementHabit = "Cold face splash & 10 pushups immediately upon craving spike",
                    triggerCue = "Late night boredom, loneliness, fatigue in bed",
                    xpReward = 80
                ),
                // Bad Habit: Social Media Doomscrolling
                HabitEntity(
                    title = "Taper Social Media Doomscrolling",
                    description = "Stage 2 Underload: Hard cap of 25 mins/day total. Grayscale screen enabled.",
                    type = HabitType.BAD,
                    category = HabitCategory.SOCIAL_MEDIA,
                    streak = 6,
                    bestStreak = 10,
                    reminderTime = "13:00",
                    underloadStage = 2,
                    currentDailyAllowance = 25,
                    targetDailyAllowance = 10,
                    underloadUnit = "mins",
                    reductionPercent = 50,
                    nextPhaseUnlockedAtDays = 7,
                    daysInCurrentPhase = 6,
                    replacementHabit = "Open Kindle or paper book instead of Instagram/TikTok",
                    triggerCue = "Waiting in line, bathroom breaks, transition periods",
                    xpReward = 60
                ),
                // Bad Habit: Nicotine / Vaping / Drugs
                HabitEntity(
                    title = "Vaping & Nicotine Tapering",
                    description = "Stage 3 Underload: 4 puffs maximum per craving interval, 90 mins delay between uses.",
                    type = HabitType.BAD,
                    category = HabitCategory.DRUGS_SUBSTANCE,
                    streak = 4,
                    bestStreak = 8,
                    reminderTime = "11:00",
                    underloadStage = 3,
                    currentDailyAllowance = 12,
                    targetDailyAllowance = 0,
                    underloadUnit = "puffs",
                    reductionPercent = 70,
                    nextPhaseUnlockedAtDays = 10,
                    daysInCurrentPhase = 4,
                    replacementHabit = "Chew strong peppermint gum & 4-7-8 deep breathing",
                    triggerCue = "After meals, driving, stressful work deadlines",
                    xpReward = 90
                ),
                // Bad Habit: Compulsive & Toxic Gaming
                HabitEntity(
                    title = "Unhealthy Gaming Moderation",
                    description = "Stage 1 Underload: Set strict 60 min timer per evening. No ranked matchmaking after 9 PM.",
                    type = HabitType.BAD,
                    category = HabitCategory.GAMING,
                    streak = 5,
                    bestStreak = 12,
                    reminderTime = "20:00",
                    underloadStage = 1,
                    currentDailyAllowance = 60,
                    targetDailyAllowance = 30,
                    underloadUnit = "mins",
                    reductionPercent = 30,
                    nextPhaseUnlockedAtDays = 7,
                    daysInCurrentPhase = 5,
                    replacementHabit = "Play acoustic guitar or bodyweight workout",
                    triggerCue = "Escaping evening work stress or procrastination",
                    xpReward = 65
                ),
                // Bad Habit: Junk Food & Sugar Binging
                HabitEntity(
                    title = "Junk Food & Ultra-Processed Snacks",
                    description = "Stage 2 Underload: Zero liquid sugar, max 1 single dark chocolate square.",
                    type = HabitType.BAD,
                    category = HabitCategory.JUNK_FOOD,
                    streak = 8,
                    bestStreak = 8,
                    reminderTime = "15:30",
                    underloadStage = 2,
                    currentDailyAllowance = 1,
                    targetDailyAllowance = 0,
                    underloadUnit = "treats",
                    reductionPercent = 60,
                    nextPhaseUnlockedAtDays = 10,
                    daysInCurrentPhase = 8,
                    replacementHabit = "Drink sparkling mineral water with fresh lemon slice",
                    triggerCue = "3 PM afternoon slump, watching TV shows",
                    xpReward = 70
                ),
                // Bad Habit: Procrastination & Task Avoidance
                HabitEntity(
                    title = "Overcome Task Procrastination",
                    description = "Stage 2 Underload: Apply 5-minute activation rule before checking any tabs.",
                    type = HabitType.BAD,
                    category = HabitCategory.PROCRASTINATION,
                    streak = 11,
                    bestStreak = 15,
                    reminderTime = "09:30",
                    underloadStage = 2,
                    currentDailyAllowance = 15,
                    targetDailyAllowance = 0,
                    underloadUnit = "delay-mins",
                    reductionPercent = 75,
                    nextPhaseUnlockedAtDays = 14,
                    daysInCurrentPhase = 11,
                    replacementHabit = "Set timer for just 3 minutes of friction-free draft writing",
                    triggerCue = "Starting ambiguous complex project tasks",
                    xpReward = 75
                ),
                // Bad Habit: Oversleeping & Sleep Inertia
                HabitEntity(
                    title = "Stop Morning Snoozing & Oversleeping",
                    description = "Stage 2 Underload: Feet on the floor within 60 seconds of alarm. No second snooze.",
                    type = HabitType.BAD,
                    category = HabitCategory.OVERSLEEPING,
                    streak = 7,
                    bestStreak = 12,
                    reminderTime = "06:30",
                    underloadStage = 2,
                    currentDailyAllowance = 1,
                    targetDailyAllowance = 0,
                    underloadUnit = "snoozes",
                    reductionPercent = 80,
                    nextPhaseUnlockedAtDays = 10,
                    daysInCurrentPhase = 7,
                    replacementHabit = "Drink 500ml cold water sitting by bedside table",
                    triggerCue = "Cold bedroom, checking phone notifications under covers",
                    xpReward = 65
                ),
                // Good Habit: Morning Sunlight & Hydration
                HabitEntity(
                    title = "Morning Sunlight & Hydration",
                    description = "Get 10-15 mins of natural outdoor sunlight within 30 mins of waking to set cortisol & circadian clock.",
                    type = HabitType.GOOD,
                    category = HabitCategory.HEALTH,
                    streak = 14,
                    bestStreak = 21,
                    reminderTime = "07:00",
                    xpReward = 50
                ),
                // Good Habit: 30-Min Workout
                HabitEntity(
                    title = "Daily Physical Training",
                    description = "Resistance training or cardiovascular exercise to burn cortisol and elevate baseline dopamine.",
                    type = HabitType.GOOD,
                    category = HabitCategory.FITNESS,
                    streak = 8,
                    bestStreak = 14,
                    reminderTime = "17:30",
                    xpReward = 75
                ),
                // Good Habit: Deep Work Block
                HabitEntity(
                    title = "90-Min Deep Work Sprint",
                    description = "Zero notifications, single-task uninterrupted high value output.",
                    type = HabitType.GOOD,
                    category = HabitCategory.PRODUCTIVITY,
                    streak = 12,
                    bestStreak = 18,
                    reminderTime = "10:00",
                    xpReward = 70
                ),
                // Good Habit: Evening Journal & Sleep Prep
                HabitEntity(
                    title = "Evening Wind-Down & No Screens",
                    description = "All blue-light screens off by 10:00 PM, 5 minutes of gratitude reflection.",
                    type = HabitType.GOOD,
                    category = HabitCategory.MINDFULNESS,
                    streak = 6,
                    bestStreak = 10,
                    reminderTime = "21:45",
                    xpReward = 55
                )
            )

            for (habit in initialHabits) {
                habitDao.insertHabit(habit)
            }
        }

        // 3. App Blocker Initial List
        if (blockerDao.getBlockerCount() == 0) {
            val blockers = listOf(
                AppBlockerConfigEntity(
                    packageName = "com.instagram.android",
                    appName = "Instagram",
                    category = "Social Media",
                    isBlocked = true,
                    dailyLimitMinutes = 20,
                    usedTodayMinutes = 12,
                    strictLockActive = true,
                    iconIdentifier = "instagram"
                ),
                AppBlockerConfigEntity(
                    packageName = "com.zhiliaoapp.musically",
                    appName = "TikTok",
                    category = "Social Media",
                    isBlocked = true,
                    dailyLimitMinutes = 15,
                    usedTodayMinutes = 5,
                    strictLockActive = true,
                    iconIdentifier = "tiktok"
                ),
                AppBlockerConfigEntity(
                    packageName = "com.reddit.frontpage",
                    appName = "Reddit",
                    category = "Social Media",
                    isBlocked = true,
                    dailyLimitMinutes = 25,
                    usedTodayMinutes = 18,
                    strictLockActive = false,
                    iconIdentifier = "reddit"
                ),
                AppBlockerConfigEntity(
                    packageName = "com.google.android.youtube",
                    appName = "YouTube Shorts",
                    category = "Video & Shorts",
                    isBlocked = true,
                    dailyLimitMinutes = 30,
                    usedTodayMinutes = 22,
                    strictLockActive = false,
                    iconIdentifier = "youtube"
                ),
                AppBlockerConfigEntity(
                    packageName = "com.android.chrome",
                    appName = "Chrome (SafeSearch Shield)",
                    category = "Adult & Web Filter",
                    isBlocked = false,
                    dailyLimitMinutes = 60,
                    usedTodayMinutes = 35,
                    strictLockActive = true,
                    iconIdentifier = "chrome"
                ),
                AppBlockerConfigEntity(
                    packageName = "tv.twitch.android.app",
                    appName = "Twitch",
                    category = "Gaming Stream",
                    isBlocked = true,
                    dailyLimitMinutes = 20,
                    usedTodayMinutes = 8,
                    strictLockActive = false,
                    iconIdentifier = "twitch"
                )
            )
            blockerDao.insertAll(blockers)
        }

        // 4. Community Testimonials & Newsletter
        if (communityDao.getCount() == 0) {
            val testimonials = listOf(
                TestimonialEntity(
                    authorName = "Marcus V.",
                    avatarInitial = "M",
                    streakBadge = "90 Days Clean",
                    category = HabitCategory.PORN_ADULT,
                    title = "How Progressive Underload Saved My Marriage & Self-Worth",
                    story = "Cold turkey failed me for 5 years. I would last 3 days, feel insane craving spikes, and binge. Habit Life's progressive underload taught me that my prefrontal cortex was fatigued. By setting DNS blockers, removing phone charging from the bedroom, and using the 3-minute Urge Surfing tool whenever a trigger hit, my brain re-sensitized to real life. Now at 90 days, the brain fog is completely gone.",
                    practicalTip = "Never negotiate with an urge while lying in bed. Get vertical within 5 seconds and splash icy cold water on your temples to activate the mammalian dive reflex.",
                    likesCount = 58,
                    datePosted = "2 days ago"
                ),
                TestimonialEntity(
                    authorName = "Elena R.",
                    avatarInitial = "E",
                    streakBadge = "60 Days Tapered",
                    category = HabitCategory.SOCIAL_MEDIA,
                    title = "From 6 Hours Screen Time to 45 Minutes of Deep Work",
                    story = "I used to wake up and immediately lose 90 minutes scrolling TikTok and Instagram. My attention span was shredded. In Stage 1 of underload, I simply logged my triggers without judging myself. In Stage 2, I locked apps between 8 AM and 6 PM. My reading habit resurrected, and I got promoted at my firm last week.",
                    practicalTip = "Turn your phone screen to black & white (Grayscale). Silicon Valley algorithms rely on hyper-vibrant saturation. Without color, Instagram feels like a stale newspaper.",
                    likesCount = 42,
                    datePosted = "Yesterday"
                ),
                TestimonialEntity(
                    authorName = "David K.",
                    avatarInitial = "D",
                    streakBadge = "75 Days Sober",
                    category = HabitCategory.DRUGS_SUBSTANCE,
                    title = "Breaking Nicotine Vaping through Micro-Delays",
                    story = "Whenever I craved my vape, my pulse would spike. Instead of telling myself 'I can never have this again', the app taught me the Marlatt wave: wait 15 minutes. 90% of urges dissolve within 7 minutes. Pair that with cinnamon gum and my lung capacity is back.",
                    practicalTip = "Urges are like ocean waves. You don't fight a wave—you paddle on top of it until it runs out of momentum.",
                    likesCount = 67,
                    datePosted = "3 days ago"
                ),
                TestimonialEntity(
                    authorName = "Siddharth P.",
                    avatarInitial = "S",
                    streakBadge = "30 Days Moderated",
                    category = HabitCategory.GAMING,
                    title = "Escaping the Ranked Matchmaking Black Hole",
                    story = "I played 6 hours a day to escape college anxiety. Progressive underload cut it down to 60 minutes only on weekends. My sleep returned, grades improved, and I actually enjoy games again instead of using them as emotional anesthesia.",
                    practicalTip = "Pack away your gaming controller or mouse in a locked drawer after every session. Friction is your best defense against mindless autopilot.",
                    likesCount = 31,
                    datePosted = "5 days ago"
                )
            )
            communityDao.insertAll(testimonials)
        }

        // 5. Scientific Research & Evidence-Based Bot Stories
        if (scienceDao.getCount() == 0) {
            val stories = listOf(
                ScienceStoryEntity(
                    title = "The Neurobiology of Dopamine Downregulation",
                    category = "Neuroscience",
                    researchers = "Dr. Andrew Huberman (Stanford) & Dr. Anna Lembke (Author of Dopamine Nation)",
                    readTimeMinutes = 4,
                    summary = "Why intense superstimuli (porn, drugs, gaming, doomscrolling) drop your baseline mood and how neural re-sensitization works.",
                    content = """
### The Dopamine Pleasure-Pain Balance
In the human brain, pleasure and pain are co-located in the same neural circuitry. Whenever you experience an artificial superstimulus—such as high-speed pornography, concentrated nicotine, or hyper-stimulating video games—the brain releases massive bursts of dopamine.

To maintain homeostasis, your brain's neuroreceptors (D2 receptors) rapidly downregulate (turn off). In physiological terms, the balance tilts heavily toward the pain side to counter the sudden pleasure spike.

### Why Cold Turkey Often Fails
When an individual immediately stops an addiction cold turkey, the dopamine baseline drops drastically below the original normal level, resulting in:
- Anhedonia (inability to feel pleasure from simple things)
- Acute anxiety and irritability
- Severe craving spikes that overwhelm willpower

### The Science of Progressive Underload
Progressive underload allows neural receptors to gradually re-sensitize over 3 to 6 weeks without triggering catastrophic dopamine withdrawal crashes. By tapering frequency and extending latency (the delay between cue and consumption), prefrontal cortex neuroplasticity is steadily restored.
                    """.trimIndent(),
                    actionableStrategy = "When an intense craving occurs, do not fight it with white-knuckle willpower. Introduce a mandatory 15-minute delay buffer and do 20 repetitions of deep rhythmic breathing.",
                    xpReward = 100,
                    isCompleted = false
                ),
                ScienceStoryEntity(
                    title = "The Marlatt Urge Surfing Protocol",
                    category = "Relapse Prevention",
                    researchers = "Dr. G. Alan Marlatt (University of Washington, Addictive Behaviors Research Center)",
                    readTimeMinutes = 3,
                    summary = "Evidence-based mindfulness technique that treats cravings as finite physiological waves that naturally peak and dissipate within minutes.",
                    content = """
### The Anatomy of an Urge
Dr. G. Alan Marlatt discovered that cravings do not continuously escalate until you break. Instead, an urge behaves exactly like an ocean wave:
1. **The Swell:** Triggered by a cue (stress, sight, fatigue).
2. **The Crest:** Intensity peaks at roughly 3 to 7 minutes.
3. **The Dissipation:** If not fueled by mental rumination or physical action, dopamine receptor firing subsides.

### Step-by-Step Urge Surfing
1. **Acknowledge:** Name the craving non-judgmentally: 'I am experiencing an urge to scroll/use.'
2. **Body Scan:** Locate where the sensation sits physically (tightness in chest, restlessness in hands, warmth in stomach).
3. **Breathe Through:** Focus entirely on slow, extended exhalations. The parasympathetic nervous system decelerates heart rate and diminishes impulsive urges.
                    """.trimIndent(),
                    actionableStrategy = "Use the built-in Habit Life 3-Minute Urge Surfer timer whenever a craving spikes above level 5. Do not make a decision until the timer completes.",
                    xpReward = 100,
                    isCompleted = false
                ),
                ScienceStoryEntity(
                    title = "Progressive Underload vs. The Abstinence Violation Effect",
                    category = "Behavioral Science",
                    researchers = "Dr. Judson Brewer (Brown University) & Dr. Roy Baumeister",
                    readTimeMinutes = 4,
                    summary = "Overcoming the 'What-The-Hell' effect through structured harm reduction and progressive reduction benchmarks.",
                    content = """
### The Abstinence Violation Effect (AVE)
The greatest danger in addiction recovery is binary thinking: 'I was 100% clean, I slipped once, therefore all progress is lost, so I might as well binge.' Psychologists term this the Abstinence Violation Effect.

Progressive underload treats behavioral change like weight training in reverse. If an athlete bench presses 200 lbs, they do not jump to 0 or 400 immediately. 

### Why Progressive Underload Prevents Catastrophic Relapses:
- **Quantified Quotas:** Instead of total immediate perfection, you establish non-negotiable step-down targets.
- **Compassionate Data Collection:** A slip-up is viewed as a telemetry signal (what was the cue?) rather than a moral failure.
- **Friction Engineering:** Adding 20 seconds of friction between impulse and behavior decreases relapses by over 70%.
                    """.trimIndent(),
                    actionableStrategy = "Focus on honoring your daily allowance ceiling. If you stay within your underload phase quota, you win that day's clean streak.",
                    xpReward = 100,
                    isCompleted = false
                ),
                ScienceStoryEntity(
                    title = "Circadian Biology & Sleep Procrastination",
                    category = "Sleep Architecture",
                    researchers = "Dr. Matthew Walker (UC Berkeley, Author of Why We Sleep)",
                    readTimeMinutes = 3,
                    summary = "How late-night blue light suppresses melatonin, triggering Revenge Bedtime Procrastination and morning sleep inertia.",
                    content = """
### The Melatonin Suppression Loop
Exposure to short-wavelength blue light (smartphones, gaming monitors) between 9 PM and midnight tricks the suprachiasmatic nucleus into believing it is high noon. Melatonin production is delayed by up to 3 hours.

As tiredness accumulates while dopamine is artificially maintained through infinite scrolling, individuals engage in 'Revenge Bedtime Procrastination'—sacrificing vital REM sleep for artificial stimulation.

### Restoring Your Circadian Anchor
1. Set a fixed wake-up time regardless of when you slept.
2. View 100,000 lux outdoor morning photons within 30 minutes of waking.
3. Enforce a bedroom digital blackout 45 minutes prior to sleep.
                    """.trimIndent(),
                    actionableStrategy = "Charge your phone outside your bedroom tonight. Put a physical book on your nightstand.",
                    xpReward = 100,
                    isCompleted = false
                )
            )
            scienceDao.insertAll(stories)
        }

        // 6. Porn & Sexual Content Clean Tracker
        val pornTrackerDao = database.pornTrackerDao()
        if (pornTrackerDao.getPornTrackerOnce() == null) {
            pornTrackerDao.insertOrUpdate(
                com.example.data.model.PornCleanTrackerEntity(
                    id = 1,
                    cleanSinceMillis = System.currentTimeMillis() - (18L * 24 * 60 * 60 * 1000),
                    daysWithoutSearching = 18,
                    bestDaysWithoutSearching = 24,
                    totalSearchesBlocked = 14,
                    lastBlockedQuery = "adult video stream",
                    lastBlockedTimestamp = System.currentTimeMillis() - (2L * 24 * 60 * 60 * 1000),
                    safeSearchForceEnforced = true
                )
            )
        }

        // 7. Remove any pre-populated demo friend accounts (only keep user-added friends)
        database.friendDao().deleteDemoFriends()
        }
    }
}
