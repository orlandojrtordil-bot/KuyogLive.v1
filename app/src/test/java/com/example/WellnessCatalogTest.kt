package com.example

import com.example.data.wellness.SafetyAndEquipmentFilter
import com.example.data.wellness.WellnessCatalog
import org.junit.Assert.assertTrue
import org.junit.Test

class WellnessCatalogTest {

    @Test
    fun testAllCatalogExercisesAreEquipmentFreeAndValid() {
        val exercises = WellnessCatalog.exercises
        assertTrue("Catalog must have exercises", exercises.isNotEmpty())

        for (ex in exercises) {
            assertTrue("Exercise name must not be blank", ex.name.isNotBlank())
            assertTrue("Exercise ID must not be blank", ex.exerciseId.isNotBlank())
            assertTrue("Exercise must have at least 3 steps (found ${ex.steps.size} for ${ex.name})", ex.steps.size >= 3)
            
            val isSafe = SafetyAndEquipmentFilter.isSafeEquipmentFree(ex)
            assertTrue("Exercise '${ex.name}' must be safe and equipment-free", isSafe)
        }
    }
}
