package com.l0gic0l.phonograph.data

import com.l0gic0l.phonograph.core.Medium

/** One of the ten uses Edison foresaw. [prompt] is what to say into the machine to try it, and [medium] what to say it on. */
data class Idea(val number: Int, val title: String, val then: String, val now: String, val prompt: String, val name: String, val medium: Medium)

/** The list from "The Phonograph and its Future", North American Review, 1878, in Edison's order. */
val ideas = listOf(
    Idea(1, "Letters without a stenographer", "Letters and dictation of every kind. He thought this was what the machine was mainly for.", "The Ediphone and the Voicewriter did it for decades. Today you send voice messages and dictate to your phone.", "Dear sir, I have your letter of the 24th, and I say it back to you.", "A letter", Medium.VOICEWRITER),
    Idea(2, "Books that read themselves", "Books for blind people, or for anyone who would rather listen. He expected 40,000 words on a metal plate ten inches square.", "Audiobooks.", "Chapter one. It was a dark and stormy night.", "Chapter one", Medium.LONG_PLAY),
    Idea(3, "Teaching to speak well", "A teacher of elocution that never tires of repeating itself.", "Language courses, and every singer who listens to a take.", "She sells seashells by the seashore.", "Elocution", Medium.DIAMOND_DISC),
    Idea(4, "Music", "“The phonograph will undoubtedly be liberally devoted to music.” It was only number four.", "It became the whole business.", "Sing the first line of a song you know by heart.", "My song", Medium.GOLD_MOULDED),
    Idea(5, "The family record", "The sayings and the voices of a family, and the last words of the dying. Here, he wrote, it would outrank the photograph.", "Home videos, and the voicemail you never delete.", "Say your name, the date, and something for your grandchildren.", "Family record", Medium.BLUE_AMBEROL),
    Idea(6, "Toys and music boxes", "“A doll which may speak, sing, cry, or laugh” in time for Christmas.", "He tried in 1890, and the doll was a failure. Talking toys did come later.", "Twinkle, twinkle, little star, in your highest voice.", "Talking doll", Medium.BROWN_WAX),
    Idea(7, "Clocks that talk", "A clock that tells the hour, calls you to lunch and sends “your lover home at ten”.", "Any phone or speaker will tell you the time if you ask it.", "It is ten o'clock. Time to go home.", "Talking clock", Medium.TINFOIL),
    Idea(8, "Keeping languages alive", "To keep exactly how a language is pronounced.", "Field workers recorded songs and languages on wax. Some of them are heard nowhere else today.", "Say a word that only your family uses, and what it means.", "Our word", Medium.BROWN_WAX),
    Idea(9, "Lessons to hear again", "The teacher's explanations, kept so that a pupil can go back to them, and spelling lessons to learn by heart.", "Recorded lectures.", "Explain one thing you know well, in three sentences.", "A lesson", Medium.EDIPHONE),
    Idea(10, "A telephone that remembers", "To join it to the telephone, so that a call leaves a record behind.", "The answering machine and voicemail.", "I can't come to the phone. Please speak after the tone.", "Answering machine", Medium.EDIPHONE),
)
