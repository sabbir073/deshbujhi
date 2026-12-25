package com.smartlab.deshbujhi.feature.map


// Bangla puts "in" and "of" on the end of a name, and the ending depends on its last sound.

private const val LONG_A = 'া'
private const val NASAL = 'ঁ'
private const val O_AFTER_VOWEL = 'ও'
private const val VOWEL_SIGNS = "িীুূৃেৈোৌ"

/** "ঢাকায়", "কুমিল্লায়", "সিলেটে", "ফেনীতে": the place something happens in or goes to. */
internal fun banglaIn(name: String): String = when (name.lastSound()) {
    LONG_A -> name + "য়"
    O_AFTER_VOWEL -> name + "য়ে"
    in VOWEL_SIGNS -> name + "তে"
    else -> name + "ে"
}

/** "ঢাকার", "সিলেটের", "ফেনীর": what belongs to a place. */
internal fun banglaOf(name: String): String = when (name.lastSound()) {
    LONG_A, in VOWEL_SIGNS -> name + "র"
    O_AFTER_VOWEL -> name + "য়ের"
    else -> name + "ের"
}

private fun String.lastSound(): Char = trimEnd(NASAL).last()
