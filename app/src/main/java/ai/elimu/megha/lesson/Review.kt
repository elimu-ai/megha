package ai.elimu.megha.lesson

/** A syllable is reviewed when its probability of being recalled is below this. */
const val RECALL_THRESHOLD = 0.8f

/**
 * The syllables to review before anything else, in the order of [syllables] (most frequent first).
 *
 * @param recall the recall probability of each syllable which has been assessed
 * @param asked syllables already asked in this sitting, which are not reviewed again
 */
fun dueSyllables(syllables: List<Syllable>, recall: Map<Syllable, Float>, asked: Set<Syllable>) =
    syllables.filter { syllable ->
        val probability = recall[syllable]
        probability != null && probability < RECALL_THRESHOLD && syllable !in asked
    }
