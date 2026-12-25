package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.model.District
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NearestDistrictTest {
    private val districts = listOf(
        District(14, "ঢাকা", "Dhaka", 23.8103, 90.4125),
        District(64, "সিলেট", "Sylhet", 24.8898, 91.8698),
    )

    @Test
    fun `finds the nearest district`() {
        assertEquals("Dhaka", nearestDistrict(districts, 23.75, 90.39)?.nameEn)
        assertEquals("Sylhet", nearestDistrict(districts, 24.6, 91.7)?.nameEn)
    }

    @Test
    fun `a place far away has none`() = assertNull(nearestDistrict(districts, 51.5, -0.1))
}
