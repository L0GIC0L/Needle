package com.l0gic0l.phonograph.core

/** The kind of machine a medium is played on, for the drawing and for the way it turns. */
enum class Machine { TINFOIL, CYLINDER, DISC, OFFICE, VOICEWRITER }

/**
 * How a medium sounds. This is a model made by ear, not a measurement: a horn lets a band of tones through
 * ([low] to [high], in hertz, with a ring at [ring]), the surface hisses and crackles, and the drive is not quite steady.
 */
data class Sound(
    val low: Double,
    val high: Double,
    val ring: Double,
    val ringDb: Double,
    /** Loudness of the steady noise of the surface, 0 to 1. */
    val hiss: Double,
    /** Scratches a second at the right speed. */
    val crackle: Double,
    /** Slow and fast changes of speed, as parts of it. */
    val wow: Double,
    val flutter: Double,
    /** How far the signal is pushed into distortion; 1 is clean. */
    val drive: Double,
    val loudness: Double,
)

/** What Edison recorded on, from the first machine to the last. */
enum class Medium(
    val id: String,
    val year: String,
    val label: String,
    val machineName: String,
    val machine: Machine,
    /** Turns a minute, or null where it was a matter of the hand. */
    val rpm: Int?,
    val groovesPerInch: Int?,
    /** How long the app lets it record, in seconds. */
    val seconds: Int,
    /** How long the real one played, in words. */
    val playing: String,
    /** Plays until it is worn out in the app, and what is said about the real one. */
    val life: Int,
    val lifeText: String,
    val about: String,
    val sound: Sound,
) {
    TINFOIL(
        "tinfoil", "1877", "Tinfoil", "The first phonograph", Machine.TINFOIL, null, 10, 40, "Under a minute or so", 6, "A few plays, then it tears",
        "A sheet of foil wrapped round a grooved cylinder. A needle on a diaphragm dents the foil as you shout; run the needle over the dents and the foil shouts back. No motor: the speed is your hand.",
        Sound(330.0, 1900.0, 1000.0, 9.0, 0.300, 14.0, 0.018, 0.006, 4.5, 0.36),
    ),
    BROWN_WAX(
        "brownwax", "1888", "Brown wax", "Perfected phonograph", Machine.CYLINDER, 120, 100, 180, "Up to 3 minutes", 24, "Wears after about 20 plays",
        "A cylinder of soft wax, cut instead of dented. It was the first medium good enough to sell music on, and the owner could shave it smooth and record again.",
        Sound(240.0, 2600.0, 1150.0, 6.0, 0.085, 7.0, 0.006, 0.003, 2.2, 0.52),
    ),
    GOLD_MOULDED(
        "goldmoulded", "1902", "Gold Moulded", "Edison Standard", Machine.CYLINDER, 160, 100, 150, "About 2 minutes", 120, "Over 100 plays",
        "Hard black wax, cast in a mold made from a master that was coated with gold vapor. Before it, singers often had to repeat a song over and over to fill the shops.",
        Sound(210.0, 3200.0, 1300.0, 5.0, 0.030, 4.0, 0.004, 0.002, 1.7, 0.68),
    ),
    BLUE_AMBEROL(
        "blueamberol", "1912", "Blue Amberol", "Amberola", Machine.CYLINDER, 160, 200, 285, "Up to 4¾ minutes", 600, "Hundreds of plays; Edison claimed 3,000",
        "Bright blue celluloid on a core of plaster. The grooves are twice as close as before, so it plays twice as long, and it hardly wears. The best cylinder there was, when the world had begun to buy discs.",
        Sound(180.0, 3900.0, 1500.0, 3.5, 0.016, 1.8, 0.003, 0.0015, 1.35, 0.95),
    ),
    DIAMOND_DISC(
        "diamonddisc", "1912", "Diamond Disc", "Disc phonograph", Machine.DISC, 80, 150, 270, "Up to 4½ minutes a side", 900, "A diamond point that never needed changing",
        "Edison's answer to the flat record: a quarter of an inch thick, with a groove that goes up and down and a diamond to ride it. Audiences were invited to tell it from the living singer.",
        Sound(140.0, 4800.0, 1800.0, 2.0, 0.011, 1.0, 0.002, 0.001, 1.15, 1.2),
    ),
    LONG_PLAY(
        "longplay", "1926", "Long Play", "Console with long-play gear", Machine.DISC, 80, 450, 720, "12 minutes a side", 60, "Fine grooves that broke down easily",
        "Twelve minutes on one side, decades before the LP: three grooves where there had been one. But it was faint, about 40% as loud, and the needle skipped. Turn up the volume, and listen to the surface come up with it.",
        Sound(160.0, 4200.0, 1700.0, 2.0, 0.020, 3.0, 0.003, 0.0015, 1.1, 0.5),
    ),
    EDIPHONE(
        "ediphone", "1917", "Ediphone", "Office dictating machine", Machine.OFFICE, null, null, 480, "A few letters", 40, "Shaved smooth and used again",
        "What Edison had wanted all along: a machine for dictation. You spoke into a tube, a typist listened with ear tubes, and the wax went to the shaver to be used again.",
        Sound(300.0, 2900.0, 1700.0, 7.0, 0.034, 3.5, 0.005, 0.003, 2.0, 0.62),
    ),
    VOICEWRITER(
        "voicewriter", "1953", "Voicewriter", "Edison Voicewriter V.P.", Machine.VOICEWRITER, 22, null, 900, "15 minutes a side", 700, "Tougher than wax, but it could not be erased",
        "The voice recorder for the desk: an aluminum case by the designer Carl Otto and a red, see-through disc, 7 inches wide and thin enough to bend. A microphone and an amplifier do the work now. The point presses the groove into the plastic instead of cutting it, and still up and down, as in 1877. L and C marked for the typist where a letter ended and what to correct.",
        Sound(230.0, 3500.0, 1900.0, 3.0, 0.014, 1.2, 0.003, 0.0015, 1.4, 0.95),
    );

    /** Whether it is soft enough to be shaved smooth and cut again. */
    val soft: Boolean get() = this == BROWN_WAX || this == EDIPHONE

    /** Turns a second of the drum or disc. A hand turns it about once. */
    val turnsPerSecond: Double get() = when {
        rpm != null -> rpm / 60.0
        machine == Machine.TINFOIL -> 1.0
        else -> 1.5
    }

    companion object {
        /** In the order they came. */
        val inTime = listOf(TINFOIL, BROWN_WAX, GOLD_MOULDED, BLUE_AMBEROL, DIAMOND_DISC, EDIPHONE, LONG_PLAY, VOICEWRITER)

        /** As they are offered: the voice recorder first, then what led up to it. */
        val shown = listOf(VOICEWRITER) + (inTime - VOICEWRITER)

        fun of(id: String): Medium = entries.firstOrNull { it.id == id } ?: TINFOIL
    }
}
