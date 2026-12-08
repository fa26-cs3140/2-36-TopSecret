package model;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BriefJsonExporterTest {

    @Test
    void exportsMissionBriefs() {
        Mission mission = new Mission(
                1, "Test Mission", "", "2026-12-04");

        Brief brief = new Brief(
                2, "Test Brief", "2026-12-04",
                "Confidential information");

        BriefJsonExporter exporter = new BriefJsonExporter();

        String json = exporter.export(mission, List.of(brief));

        JsonObject result = JsonParser.parseString(json)
                .getAsJsonObject();

        assertEquals(1, result.get("missionId").getAsInt());
        assertEquals("Test Mission",
                result.get("missionTitle").getAsString());

        assertEquals(1, result.getAsJsonArray("briefs").size());

        JsonObject exportedBrief = result.getAsJsonArray("briefs")
                .get(0).getAsJsonObject();

        assertEquals(2, exportedBrief.get("id").getAsInt());
        assertEquals("Test Brief",
                exportedBrief.get("title").getAsString());
        assertEquals("2026-12-04",
                exportedBrief.get("date").getAsString());
        assertEquals("Confidential information",
                exportedBrief.get("text").getAsString());
    }

    @Test
    void exportsEmptyBriefList() {
        Mission mission = new Mission(
                1, "Test Mission", "", "2026-12-04");

        BriefJsonExporter exporter = new BriefJsonExporter();

        String json = exporter.export(mission, List.of());

        JsonObject result = JsonParser.parseString(json)
                .getAsJsonObject();

        assertTrue(result.getAsJsonArray("briefs").isEmpty());
    }

    @Test
    void exportsSpecialCharacters() {
        Mission mission = new Mission(
                1, "Test Mission", "", "2026-12-04");

        String text = "Agent said \"Hello\".\nNew line.";

        Brief brief = new Brief(
                2, "Test Brief", "2026-12-04", text);

        BriefJsonExporter exporter = new BriefJsonExporter();

        String json = exporter.export(mission, List.of(brief));

        JsonObject result = JsonParser.parseString(json)
                .getAsJsonObject();

        assertEquals(text, result.getAsJsonArray("briefs")
                .get(0).getAsJsonObject()
                .get("text").getAsString());
    }
}
