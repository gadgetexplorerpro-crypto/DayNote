package com.example.data.local

import com.example.data.local.entity.*

object DayNoteSeedLibrary {

    val defaultPrompts: List<WritingPromptEntity> = listOf(
        // Reflection
        WritingPromptEntity(text = "What made you smile today, even for a quiet moment?", category = "Reflection"),
        WritingPromptEntity(text = "What did you learn today that changed how you see things?", category = "Reflection"),
        WritingPromptEntity(text = "If you could relive one hour of today, which hour would it be and why?", category = "Reflection"),
        WritingPromptEntity(text = "What felt effortless today, and what took extra courage?", category = "Reflection"),
        WritingPromptEntity(text = "What conversation stayed with you after it ended?", category = "Reflection"),
        WritingPromptEntity(text = "What is something you want to release before tomorrow begins?", category = "Reflection"),
        // Gratitude
        WritingPromptEntity(text = "What are three small comforts you are grateful for today?", category = "Gratitude"),
        WritingPromptEntity(text = "Who quietly made your day lighter, and how?", category = "Gratitude"),
        WritingPromptEntity(text = "What part of your daily routine are you thankful to have right now?", category = "Gratitude"),
        WritingPromptEntity(text = "What simple sight, sound, or scent brought you peace today?", category = "Gratitude"),
        WritingPromptEntity(text = "What past challenge are you now grateful you went through?", category = "Gratitude"),
        // Personal Growth
        WritingPromptEntity(text = "What is one thing you want to improve gently over the next week?", category = "Personal Growth"),
        WritingPromptEntity(text = "Which boundary helped protect your energy recently?", category = "Personal Growth"),
        WritingPromptEntity(text = "What promise to yourself did you keep today?", category = "Personal Growth"),
        WritingPromptEntity(text = "What fear feels smaller when you write it down honestly?", category = "Personal Growth"),
        WritingPromptEntity(text = "What habit is quietly shaping the person you want to become?", category = "Personal Growth"),
        // Memories
        WritingPromptEntity(text = "What is your favorite memory from this week?", category = "Memories"),
        WritingPromptEntity(text = "Describe a place from childhood you can still picture in vivid detail.", category = "Memories"),
        WritingPromptEntity(text = "Write about a meal shared with someone you love that you never want to forget.", category = "Memories"),
        WritingPromptEntity(text = "What photograph in your mind captures a season of pure joy?", category = "Memories"),
        WritingPromptEntity(text = "Recall a rainy afternoon that turned into an unexpectedly warm memory.", category = "Memories"),
        // Creative Writing
        WritingPromptEntity(text = "Write a short letter to yourself five years from today.", category = "Creative Writing"),
        WritingPromptEntity(text = "Describe today as if it were the opening chapter of a quiet novel.", category = "Creative Writing"),
        WritingPromptEntity(text = "If today had a color, a song, and a weather forecast, what would they be?", category = "Creative Writing"),
        WritingPromptEntity(text = "Imagine finding this journal twenty years from now. What do you hope you notice?", category = "Creative Writing")
    )

    val defaultQuotes: List<QuoteEntity> = listOf(
        QuoteEntity(text = "Keeping a journal is a quiet way of telling your life that every day deserves to be remembered.", author = "DayNote Editorial", category = "Journaling"),
        QuoteEntity(text = "Fill your paper with the breathings of your heart.", author = "William Wordsworth", category = "Writing"),
        QuoteEntity(text = "Journal writing is a voyage to the interior.", author = "Christina Baldwin", category = "Reflection"),
        QuoteEntity(text = "We write to taste life twice, in the moment and in retrospect.", author = "Anais Nin", category = "Memories"),
        QuoteEntity(text = "Gratitude turns what we have into enough, and more.", author = "Melody Beattie", category = "Gratitude"),
        QuoteEntity(text = "Small daily steps, kept with patience, build a remarkable life.", author = "DayNote Editorial", category = "Growth"),
        QuoteEntity(text = "Almost everything will work again if you unplug it for a few minutes, including you.", author = "Anne Lamott", category = "Stillness"),
        QuoteEntity(text = "The quieter you become, the more you are able to hear.", author = "Rumi", category = "Mindfulness"),
        QuoteEntity(text = "Enjoy the little things, for one day you may look back and realize they were the big things.", author = "Robert Brault", category = "Memories"),
        QuoteEntity(text = "How we spend our days is, of course, how we spend our lives.", author = "Annie Dillard", category = "Presence"),
        QuoteEntity(text = "Begin each morning gently; you do not have to carry yesterday into a new page.", author = "DayNote Editorial", category = "Stillness"),
        QuoteEntity(text = "To pay attention, this is our endless and proper work.", author = "Mary Oliver", category = "Mindfulness")
    )

    val defaultCategories: List<JournalCategoryEntity> = listOf(
        JournalCategoryEntity(name = "Daily", isPrivateCategory = false),
        JournalCategoryEntity(name = "Reflections", isPrivateCategory = false),
        JournalCategoryEntity(name = "Gratitude", isPrivateCategory = false),
        JournalCategoryEntity(name = "Travel", isPrivateCategory = false),
        JournalCategoryEntity(name = "Work & Study", isPrivateCategory = false),
        JournalCategoryEntity(name = "Personal Vault", isPrivateCategory = true)
    )

    val defaultAlbums: List<MemoryAlbumEntity> = listOf(
        MemoryAlbumEntity(name = "Childhood", description = "Early chapters and treasured roots", isDefault = true),
        MemoryAlbumEntity(name = "Family", description = "Gatherings, traditions, and loved ones", isDefault = true),
        MemoryAlbumEntity(name = "Friends", description = "Laughter, late nights, and shared stories", isDefault = true),
        MemoryAlbumEntity(name = "Travel", description = "Places visited and postcards in words", isDefault = true),
        MemoryAlbumEntity(name = "Special Days", description = "Birthdays, anniversaries, and celebrations", isDefault = true),
        MemoryAlbumEntity(name = "Achievements", description = "Milestones and proud moments", isDefault = true)
    )

    val defaultTemplates: List<JournalTemplateEntity> = listOf(
        JournalTemplateEntity(
            name = "Blank Page",
            description = "An open, unguided sheet for freeform writing.",
            defaultTitle = "",
            bodyTemplate = "",
            includeDailySections = false,
            isBuiltIn = true
        ),
        JournalTemplateEntity(
            name = "Daily Diary",
            description = "Structured daily reflection with gratitude, highlights, lessons, and wins.",
            defaultTitle = "Daily Reflection",
            bodyTemplate = "Today unfolded with...",
            includeDailySections = true,
            isBuiltIn = true
        ),
        JournalTemplateEntity(
            name = "Morning Pages",
            description = "Set calm intentions and clarity for the day ahead.",
            defaultTitle = "Morning Clarity",
            bodyTemplate = "# Intentions for Today\n- \n- \n\n# What I'm Looking Forward To\n\n# One Gentle Focus\n",
            includeDailySections = false,
            isBuiltIn = true
        ),
        JournalTemplateEntity(
            name = "Evening Unwind",
            description = "Close the day peacefully and capture moments worth keeping.",
            defaultTitle = "Evening Unwind",
            bodyTemplate = "# Highlights of Today\n- \n\n# Moments of Calm\n\n# Tomorrow's Hope\n",
            includeDailySections = true,
            isBuiltIn = true
        )
    )
}
