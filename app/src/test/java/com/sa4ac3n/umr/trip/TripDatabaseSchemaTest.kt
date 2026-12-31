package com.sa4ac3n.umr.trip

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class TripDatabaseSchemaTest {
    @Test
    fun exportedSchemaSnapshotExistsForCurrentVersion() {
        val relative = "schemas/com.sa4ac3n.umr.trip.ManasekDatabase/${ManasekDatabase.SCHEMA_VERSION}.json"
        val schemaFile = listOf(File(relative), File("app/$relative")).firstOrNull { it.isFile }
        assertTrue(
            "Expected exported Room schema at $relative. Keep exportSchema = true and commit schema snapshots.",
            schemaFile != null
        )
        val content = schemaFile!!.readText()
        assertTrue(content.contains("\"version\": ${ManasekDatabase.SCHEMA_VERSION}"))
        assertTrue(content.contains("\"tableName\": \"trips\""))
        assertTrue(content.contains("\"tableName\": \"flight_segments\""))
        assertTrue(content.contains("\"tableName\": \"stays\""))
        assertTrue(content.contains("\"tableName\": \"transfers\""))
        assertTrue(content.contains("\"onDelete\": \"CASCADE\""))
    }
}
