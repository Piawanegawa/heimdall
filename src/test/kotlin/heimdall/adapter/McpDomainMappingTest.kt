package heimdall.adapter

import heimdall.domain.api.AcceptanceCriteria
import heimdall.domain.api.TextLengthViolation
import heimdall.domain.api.ValidationResult
import heimdall.domain.api.Violation
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Verifies adapter mappings for supported and unsupported domain result values. */
class McpDomainMappingTest {
    /** Checks that an unsupported criteria subtype has no protocol representation. */
    @Test
    fun `unsupported acceptance criteria has no MCP mapping`() {
        val criteria = object : AcceptanceCriteria {}

        assertNull(criteria.toMcpValuePresentation())
    }

    /** Checks that an unsupported violation subtype has no protocol representation. */
    @Test
    fun `unsupported violation has no MCP mapping`() {
        val violation = object : Violation {}

        assertNull(violation.toMcpValuePresentation())
    }

    /** Checks that an unsupported violation produces a protocol error response. */
    @Test
    fun `unsupported violation becomes an MCP error`() {
        val result = ValidationResult.Rejected(object : Violation {}).toToolResult()

        assertEquals(true, result.isError)
    }

    /** Checks structured details for the supported text length violation. */
    @Test
    fun `text length violation preserves structured details`() {
        val mapped =
            assertNotNull(TextLengthViolation(maximumCodePoints = 7, actualCodePoints = 8).toMcpValuePresentation())

        assertEquals("text_length", mapped.structured["type"]?.jsonPrimitive?.content)
        assertEquals("7", mapped.structured["maximumCodePoints"]?.jsonPrimitive?.content)
        assertEquals("8", mapped.structured["actualCodePoints"]?.jsonPrimitive?.content)
        assertTrue(mapped.readable.isNotBlank())
    }

    /** Checks accepted and rejected validation outcomes retain their status discriminator. */
    @Test
    fun `validation result maps accepted and rejected status`() {
        val accepted = ValidationResult.Accepted.toToolResult()
        val rejected = ValidationResult.Rejected(TextLengthViolation(7, 8)).toToolResult()

        assertEquals(
            "accepted",
            accepted.structuredContent
                ?.get("status")
                ?.jsonPrimitive
                ?.content,
        )
        assertEquals(
            "rejected",
            rejected.structuredContent
                ?.get("status")
                ?.jsonPrimitive
                ?.content,
        )
        assertEquals(
            "text_length",
            rejected.structuredContent
                ?.get("violation")
                ?.jsonObject
                ?.get("type")
                ?.jsonPrimitive
                ?.content,
        )
        assertNull(rejected.isError)
    }
}
