package com.example

import com.example.ai.SocraticTutorEngine
import com.example.model.CalendarClassificationEngine
import com.example.model.CalendarEventCategory
import com.google.firebase.ai.type.Schema
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class SocraticTutorEngineTest {

    @Test
    fun `tutor engine and schema builders construct cleanly`() {
        val engine = SocraticTutorEngine()
        assertNotNull(engine)

        val cmdSchema = Schema.obj(
            properties = mapOf(
                "type" to Schema.enumeration(listOf("TEXT", "LINE")),
                "inkColor" to Schema.enumeration(listOf("BLUE", "GREEN")),
                "x1" to Schema.double("Start X"),
                "y1" to Schema.double("Start Y"),
                "label" to Schema.string("Label")
            ),
            optionalProperties = listOf("label")
        )
        assertNotNull(cmdSchema)
    }

    @Test
    fun `calendar classification ignores study sessions and catches meetings`() {
        assertEquals(
            CalendarEventCategory.STUDY_IGNORED,
            CalendarClassificationEngine.classify("Calculus Revision & Study Session")
        )
        assertEquals(
            CalendarEventCategory.MEETING_CLASS,
            CalendarClassificationEngine.classify("Live Physics Lecture Meeting")
        )
    }
}
