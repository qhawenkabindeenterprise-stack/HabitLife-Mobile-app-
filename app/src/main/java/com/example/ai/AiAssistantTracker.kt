package com.example.ai

import android.content.Context
import com.example.reminder.ReminderManager

data class UpliftingMessage(
    val id: String,
    val title: String,
    val message: String,
    val category: String, // "Gut & Health", "Focus & Willpower", "Mindfulness", "Breakthrough"
    val mascotMood: String // "Happy", "Cheering", "Calm", "Supportive"
)

object AiAssistantTracker {

    private val UPLIFTING_MESSAGES = listOf(
        UpliftingMessage(
            id = "msg_1",
            title = "A gentle reminder from Mike 💜",
            message = "Every breath of yoga and glass of water strengthens your gut-brain axis. Be kind to yourself today!",
            category = "Gut & Health",
            mascotMood = "Happy"
        ),
        UpliftingMessage(
            id = "msg_2",
            title = "Proud of your progress! ✨",
            message = "You've stayed disciplined and present. Small, consistent rituals build an unshakable mindset.",
            category = "Focus & Willpower",
            mascotMood = "Cheering"
        ),
        UpliftingMessage(
            id = "msg_3",
            title = "Urge fading, peace remaining 🌊",
            message = "Cravings are only waves. Notice how your body softens when you release resistance. You've got this!",
            category = "Mindfulness",
            mascotMood = "Calm"
        ),
        UpliftingMessage(
            id = "msg_4",
            title = "Deep Focus in Motion 🚀",
            message = "Eliminating distractions unlocks your highest potential. Flow effortlessly into your next task block.",
            category = "Focus & Willpower",
            mascotMood = "Supportive"
        ),
        UpliftingMessage(
            id = "msg_5",
            title = "Nourish your inner harmony 🌸",
            message = "Your gut microbiome thrives on colorful fiber and mindful hydration. You're glowing inside out!",
            category = "Gut & Health",
            mascotMood = "Happy"
        )
    )

    fun getRandomUpliftingMessage(): UpliftingMessage {
        return UPLIFTING_MESSAGES.random()
    }

    fun getAllMessages(): List<UpliftingMessage> = UPLIFTING_MESSAGES

    fun sendUpliftingNotification(context: Context, customCategory: String? = null): UpliftingMessage {
        val selected = if (customCategory != null) {
            UPLIFTING_MESSAGES.firstOrNull { it.category == customCategory } ?: getRandomUpliftingMessage()
        } else {
            getRandomUpliftingMessage()
        }

        val reminderManager = ReminderManager(context)
        reminderManager.triggerTestNotification(
            title = selected.title,
            message = selected.message
        )
        return selected
    }
}
