package com.smartlab.deshbujhi.feature.map

import org.junit.Assert.assertEquals
import org.junit.Test

class BanglaNamesTest {

    @Test
    fun `a name gets the ending of its last sound`() {
        val expected = mapOf(
            "ঢাকা" to ("ঢাকায়" to "ঢাকার"),
            "সিলেট" to ("সিলেটে" to "সিলেটের"),
            "ফেনী" to ("ফেনীতে" to "ফেনীর"),
            "নওগাঁ" to ("নওগাঁয়" to "নওগাঁর"),
            "ঠাকুরগাঁও" to ("ঠাকুরগাঁওয়ে" to "ঠাকুরগাঁওয়ের"),
            "গোপালগঞ্জ" to ("গোপালগঞ্জে" to "গোপালগঞ্জের"),
        )
        expected.forEach { (name, forms) ->
            assertEquals(forms.first, banglaIn(name))
            assertEquals(forms.second, banglaOf(name))
        }
    }
}
