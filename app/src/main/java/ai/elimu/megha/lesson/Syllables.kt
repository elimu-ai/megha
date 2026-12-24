package ai.elimu.megha.lesson

enum class Consonant(val key: String, val letter: String) {
    MA("m", "म"), NA("n", "न"), SA("s", "स"), LA("l", "ल"), RA("r", "र")
}

enum class Vowel(val key: String, val letter: String, val matra: String) {
    AA("aa", "आ", "ा"), II("ii", "ई", "ी"), UU("uu", "ऊ", "ू"), E("e", "ए", "े"), O("o", "ओ", "ो")
}

data class Syllable(val consonant: Consonant, val vowel: Vowel) {
    /** Also the name of the syllable's audio clip. */
    val id = "${consonant.key}_${vowel.key}"
    val text = consonant.letter + vowel.matra
}

val ALL_SYLLABLES = Consonant.entries.flatMap { consonant -> Vowel.entries.map { Syllable(consonant, it) } }
