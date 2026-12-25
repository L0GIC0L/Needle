package com.l0gic0l.phonograph.data

import com.l0gic0l.phonograph.core.Medium

/** The parts of the story. [turn] is the color of each, in degrees round the color wheel from the theme's own. */
enum class Chapter(val label: String, val turn: Float) {
    INVENTION("Invention", 0f), WAX("Wax", -40f), MUSIC("Music", 60f), DISCS("Discs", 120f), OFFICE("Office", -90f), AFTER("After", 170f)
}

/** Where a fact was read. */
enum class Source(val label: String, val url: String) {
    LOC_CYLINDER("Library of Congress: History of the Cylinder Phonograph", "https://www.loc.gov/collections/edison-company-motion-pictures-and-sound-recordings/articles-and-essays/history-of-edison-sound-recordings/history-of-the-cylinder-phonograph/"),
    LOC_TONE("Library of Congress blog: Is It Live or Is It Edison?", "https://blogs.loc.gov/now-see-hear/2015/05/is-it-live-or-is-it-edison/"),
    PATENT("US patent 200,521", "https://patents.google.com/patent/US200521A/en"),
    REVIEW("Phonozoic: The Phonograph and its Future, 1878", "https://phonozoic.net/primtexts/n0020.htm"),
    WIKI_PHONOGRAPH("Wikipedia: Phonograph", "https://en.wikipedia.org/wiki/Phonograph"),
    WIKI_CYLINDER("Wikipedia: Phonograph cylinder", "https://en.wikipedia.org/wiki/Phonograph_cylinder"),
    WIKI_BLUE("Wikipedia: Blue Amberol Records", "https://en.wikipedia.org/wiki/Blue_Amberol_Records"),
    WIKI_DISC("Wikipedia: Edison Disc Record", "https://en.wikipedia.org/wiki/Edison_Disc_Record"),
    WIKI_RECORDS("Wikipedia: Edison Records", "https://en.wikipedia.org/wiki/Edison_Records"),
    COOPER_HEWITT("Cooper Hewitt: Edison Voicewriter Dictating Machine", "https://collection.cooperhewitt.org/objects/18652819/"),
    SLSA("State Library of South Australia: The Edison Voicewriter and its Diamond Discs", "https://www.slsa.sa.gov.au/spinning-back-time-edison-voicewriter-and-its-diamond-discs"),
    TELEVOICE("Old Telephone Room: 1952 Edison TeleVoicewriter", "https://www.oldtelephoneroom.ca/1952-edison-televoicewriter/"),
    OFFICE_WOMEN("Material Culture Review: Men, Women and Machines", "https://journals.lib.unb.ca/index.php/MCR/article/download/17861/22102?inline=1"),
    WIKI_DOLL("Wikipedia: Edison's Phonograph Doll", "https://en.wikipedia.org/wiki/Edison%27s_Phonograph_Doll"),
    UCSB_GOLD("UC Santa Barbara: Edison Gold-Moulded Cylinders", "https://cylinders.library.ucsb.edu/history-goldmoulded.php"),
    UCSB_LONG("UC Santa Barbara: The Edison Long-Playing Record", "https://adp.library.ucsb.edu/index.php/resources/detail/429"),
    NPS_EARLY("National Park Service: Very Early Recorded Sound", "https://www.nps.gov/edis/learn/photosmultimedia/very-early-recorded-sound.htm"),
    NPS_DOLL("National Park Service: The Edison Talking Doll Record", "https://www.nps.gov/edis/learn/photosmultimedia/a-cultural-history-of-the-edison-talking-doll-record.htm"),
    OFFICE_MUSEUM("Early Office Museum: Dictating Machines", "https://officemuseum.com/dictating_machines.htm"),
}

/** One moment of the history. [line] is seen at once and [story] when it is opened. */
data class Moment(val year: Int, val date: String, val title: String, val line: String, val story: String, val chapter: Chapter, val source: Source, val medium: Medium? = null)

val history = listOf(
    Moment(
        1877, "Summer 1877", "A voice leaves a mark", "While working on the telephone and telegraph, Edison sees how to catch a voice.",
        "Edison was looking for ways to keep telephone messages as a telegraph keeps its dots and dashes. A diaphragm that trembles with the voice can push a point; a point can dent a moving strip. Pull the strip past the point again and the diaphragm should tremble the same way. Between May and July he had the principle.",
        Chapter.INVENTION, Source.WIKI_PHONOGRAPH,
    ),
    Moment(
        1877, "November 21, 1877", "Announced", "The world reads about a machine that talks.",
        "Edison announced the phonograph on November 21. It was to do two things nobody had done together: write sound down, and read it back.",
        Chapter.INVENTION, Source.WIKI_PHONOGRAPH,
    ),
    Moment(
        1877, "December 1877", "“Mary had a little lamb”", "The machinist John Kruesi builds it, Edison shouts a nursery rhyme, and tinfoil says it back.",
        "A brass cylinder with a groove, a sheet of tinfoil round it, a crank, and two diaphragms with needles: one to speak, one to listen. Sources give different days for the first test. In December the machine stood on a desk at Scientific American and spoke to the editors by itself.",
        Chapter.INVENTION, Source.LOC_CYLINDER, Medium.TINFOIL,
    ),
    Moment(
        1878, "February 19, 1878", "Patent 200,521", "Filed on Christmas Eve, granted in eight weeks.",
        "The patent describes a groove cut round the cylinder from end to end, “say, ten grooves to the inch”, and foil as the thing to write on. It already thinks of copies: a record could be cast in plaster of Paris, and foil pressed on the cast.",
        Chapter.INVENTION, Source.PATENT, Medium.TINFOIL,
    ),
    Moment(
        1878, "January 24, 1878", "A company for showing off", "The Edison Speaking Phonograph Company takes the machine on tour.",
        "Edison was paid $10,000 and 20% of the profits. People came to hear their own voices, but the foil tore after a few plays and only an expert could work it. When the novelty was gone, so was the business, and Edison turned to the electric light.",
        Chapter.INVENTION, Source.LOC_CYLINDER, Medium.TINFOIL,
    ),
    Moment(
        1878, "May–June 1878", "Ten uses for a talking machine", "Edison writes down what it will be good for. Dictation comes first and music fourth.",
        "In “The Phonograph and its Future” in the North American Review, he foresaw audiobooks, talking toys, clocks that speak and the voices of families kept for their grandchildren. The Ideas page of this app has all ten.",
        Chapter.INVENTION, Source.REVIEW,
    ),
    Moment(
        1886, "May 4, 1886", "Rivals cut into wax", "Chichester Bell and Charles Tainter patent the graphophone.",
        "Alexander Graham Bell had put his Volta Prize of $10,000 into a laboratory. Its people took up where Edison had stopped: they cut the sound into wax instead of denting foil. They offered to work with Edison. He refused, and went back to his own machine.",
        Chapter.WAX, Source.LOC_CYLINDER, Medium.BROWN_WAX,
    ),
    Moment(
        1888, "June 29, 1888", "4,000 voices from 100 yards", "The improved phonograph hears Handel at the Crystal Palace in London.",
        "Colonel George Gouraud, Edison's man in London, recorded a performance of “Israel in Egypt”. The cylinder still exists. A note on it says that the choir of 4,000 was over 100 yards away.",
        Chapter.WAX, Source.NPS_EARLY, Medium.BROWN_WAX,
    ),
    Moment(
        1888, "July 14, 1888", "Rented to offices", "The North American Phonograph Company leases phonographs to businesses.",
        "Edison and the investor Jesse Lippincott both believed that dictation was the future. Stenographers did not, and the machines broke down. What did earn money was a slot for a coin: people paid to hear a song.",
        Chapter.OFFICE, Source.LOC_CYLINDER, Medium.BROWN_WAX,
    ),
    Moment(
        1888, "October 5, 1888", "“Astonished and somewhat terrified”", "Arthur Sullivan records a warning about all the bad music to come.",
        "After a dinner in London the composer of “The Mikado” spoke a message to Edison. He was astonished at the wonderful power of the machine, and worried that so much bad music might be put on record forever. The earliest known recording of Edison's own voice was made in the same month.",
        Chapter.WAX, Source.NPS_EARLY, Medium.BROWN_WAX,
    ),
    Moment(
        1889, "1889", "Music for sale", "The first recorded cylinders are sold.",
        "A record was made by playing the piece again, for a row of machines at once. Brown wax was soft: it could wear out after as few as 20 plays. But a cylinder could be shaved smooth, and its owner could record on it at home.",
        Chapter.MUSIC, Source.WIKI_CYLINDER, Medium.BROWN_WAX,
    ),
    Moment(
        1890, "April 1890", "The talking doll", "Edison's saddest toy is on sale for a few weeks.",
        "She was 22 inches tall and had a tiny phonograph in her chest that said one nursery rhyme when you turned a crank in her back. She was hard to understand and sounded eerie. Production stopped within a month of the launch.",
        Chapter.WAX, Source.NPS_DOLL,
    ),
    Moment(
        1894, "1894–1896", "Bankrupt, then back", "Edison lets one company fail so that he can start another.",
        "The North American Phonograph Company went bankrupt in 1894. That kept Edison from selling machines until he had his rights back. In January 1896 he started the National Phonograph Company, and this time it was for the home.",
        Chapter.MUSIC, Source.LOC_CYLINDER,
    ),
    Moment(
        1898, "1898–1899", "A phonograph for every parlor", "The Standard costs $20 and the little Gem $7.50.",
        "Springs drove them now, so nobody had to keep the crank steady. At the other end stood the Concert at $125, with fat cylinders that were louder and cost $4 each.",
        Chapter.MUSIC, Source.LOC_CYLINDER, Medium.GOLD_MOULDED,
    ),
    Moment(
        1902, "1901–1902", "Gold Moulded", "A mold replaces the singer who sang the same song all day.",
        "A wax master was coated with gold vapor, plated, and became a mold. Each mold cast 120 to 150 cylinders a day of a harder black wax. The speed settled at 160 turns a minute. By the middle of 1904 a cylinder cost 35 cents.",
        Chapter.MUSIC, Source.LOC_CYLINDER, Medium.GOLD_MOULDED,
    ),
    Moment(
        1908, "November 1908", "Four minutes", "Amberol cylinders double the playing time with grooves twice as close.",
        "At 200 grooves to the inch instead of 100, a cylinder lasted up to four minutes. The wax was harder, but also brittle. Meanwhile the flat disc was winning: it was easier to press, to store and to post.",
        Chapter.MUSIC, Source.LOC_CYLINDER, Medium.BLUE_AMBEROL,
    ),
    Moment(
        1912, "October 1912", "Edison gives in to the disc", "But his Diamond Disc has to be better than everyone else's.",
        "It was almost a quarter of an inch thick, ran at exactly 80 turns a minute, and its groove went up and down like that of a cylinder. No steel needle to change: a diamond rode it. It could not play other makers' records, and theirs could not play his. The Library of Congress gives 1913 as the year it came out.",
        Chapter.DISCS, Source.WIKI_DISC, Medium.DIAMOND_DISC,
    ),
    Moment(
        1912, "November 1912", "Blue Amberol", "A cylinder that hardly wears out, in the brightest blue.",
        "Celluloid on a core of plaster. It survived hundreds of plays, and Edison claimed 3,000. From January 1915 most were copied from Diamond Discs, by setting a disc player in front of a cylinder recorder.",
        Chapter.MUSIC, Source.WIKI_BLUE, Medium.BLUE_AMBEROL,
    ),
    Moment(
        1915, "1915–1925", "Tone tests", "The lights go out. Is it the singer, or the machine?",
        "Artists sang beside a Diamond Disc phonograph and stopped in the middle of a line. In the dark, listeners were to guess which one went on. There were more than 4,000 such evenings between 1915 and 1920, one of them with Anna Case at Carnegie Hall on March 10, 1920.",
        Chapter.DISCS, Source.LOC_TONE, Medium.DIAMOND_DISC,
    ),
    Moment(
        1917, "End of 1917", "The Ediphone", "The first idea comes true after all: a machine for letters.",
        "Edison had brought out a new Business Phonograph in 1904, and from the end of 1917 it was sold as the Ediphone. A letter was spoken into a tube, typed from ear tubes, and then the wax was shaved for the next one. The entertainment business would end; this one went on for decades.",
        Chapter.OFFICE, Source.OFFICE_MUSEUM, Medium.EDIPHONE,
    ),
    Moment(
        1920, "1920", "The peak", "Diamond Discs sell better than ever, and then radio arrives.",
        "Sales were highest in 1920. Edison chose much of the music himself and was slow to follow the public's taste. In the years that followed radio brought music home for nothing.",
        Chapter.DISCS, Source.WIKI_RECORDS, Medium.DIAMOND_DISC,
    ),
    Moment(
        1926, "October 1926", "A long-playing record", "Up to 40 minutes on one disc, and nobody wants it.",
        "Three grooves went where there had been one: 450 to the inch. A 10-inch side played 12 minutes and a 12-inch side 20. But it was faint, the groove walls broke down, and most of it was old dinner music. Only 14 were ever issued.",
        Chapter.DISCS, Source.UCSB_LONG, Medium.LONG_PLAY,
    ),
    Moment(
        1927, "August 1927", "The microphone, late", "Edison changes to electrical recording, two years after the others.",
        "For fifty years the voice itself had moved the needle. Victor, Columbia and Brunswick had already gone over to microphones and amplifiers. Edison was the last of the big makers to do so.",
        Chapter.DISCS, Source.WIKI_RECORDS,
    ),
    Moment(
        1929, "October 1929", "The last record", "Edison leaves the music business one day before the crash.",
        "In August he had at last brought out ordinary records for a steel needle, about a hundred of them. In late October, a day before the stock market fell, it was over: 52 years after the tinfoil. He was 82. The factory went on to build radios and Ediphones.",
        Chapter.DISCS, Source.WIKI_DISC,
    ),
    Moment(
        1945, "1945", "Voicewriter", "The office machine moves from wax to a red plastic disc.",
        "Edison had died in 1931, but his company still made machines to talk to. The Voicewriter came to market at the end of the war. Its “Diamond Discs” were 7 inches wide, flexible and see-through red. They lasted longer and sounded better than wax, but they could not be shaved and used again.",
        Chapter.OFFICE, Source.SLSA, Medium.VOICEWRITER,
    ),
    Moment(
        1952, "1952", "Dictating by telephone", "The TeleVoicewriter puts a handset on the desk and the recorder somewhere else.",
        "It looked like a telephone but called nobody. You picked it up and dictated, and the letter went down the wire to a recording machine, where a secretary could type it. Number ten of Edison's ideas had been to join the phonograph to the telephone.",
        Chapter.OFFICE, Source.TELEVOICE, Medium.VOICEWRITER,
    ),
    Moment(
        1953, "1953", "The V.P. Voicewriter", "Carl Otto designs a voice recorder flat enough to carry.",
        "Two inches high, ten wide and twelve deep, in aluminum. The disc turns at about 22 rounds a minute. The point does not cut: it presses the groove into the plastic, up and down as Edison had always done it. One is in the collection of the Cooper Hewitt design museum.",
        Chapter.OFFICE, Source.COOPER_HEWITT, Medium.VOICEWRITER,
    ),
    Moment(
        1962, "Summer 1962", "The Escort", "Edison's company sells a recorder that runs on batteries.",
        "It weighed 3.4 kilograms and went along on trips. By 1970 only Edison and Dictaphone still offered office recorders that wrote with a point on a belt or a disc. Everybody else had gone over to magnetic tape.",
        Chapter.OFFICE, Source.OFFICE_WOMEN,
    ),
    Moment(
        2015, "2015", "Read by light", "The dolls speak again, and nothing touches them.",
        "Some old cylinders are too frail or too bent for any needle. With IRENE-3D, made by the Lawrence Berkeley National Laboratory and the Library of Congress, a microscope maps the groove, and a computer works out what a needle would have felt. That is how the dolls of 1890 were heard again.",
        Chapter.AFTER, Source.WIKI_DOLL,
    ),
)
