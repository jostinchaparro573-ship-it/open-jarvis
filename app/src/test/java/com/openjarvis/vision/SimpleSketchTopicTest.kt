package com.openjarvis.vision

import org.junit.Assert.assertEquals
import org.junit.Test

class SimpleSketchTopicTest {
    @Test fun detectsCountercultureInSpanish() {
        assertEquals(SimpleSketchGenerator.Topic.COUNTERCULTURE,
            SimpleSketchGenerator.classifyPrompt("Dibujo sencillo de la contracultura"))
    }
    @Test fun detectsAccentedEnvironmentTerms() {
        assertEquals(SimpleSketchGenerator.Topic.ENVIRONMENT,
            SimpleSketchGenerator.classifyPrompt("Dibujo sobre contaminación"))
    }
    @Test fun fallsBackToGeneralTemplate() {
        assertEquals(SimpleSketchGenerator.Topic.GENERAL,
            SimpleSketchGenerator.classifyPrompt("Un gato en una silla"))
    }
}
