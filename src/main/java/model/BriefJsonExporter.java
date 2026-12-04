package model;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

public class BriefJsonExporter {

    private final Gson gson = new GsonBuilder()
            .setPrettyPrinting()
            .create();

    public String export(Mission mission, List<Brief> briefs) {
        Map<String, Object> data = new LinkedHashMap<>();

        data.put("missionId", mission.getId());
        data.put("missionTitle", mission.getTitle());
        data.put("briefs", briefs);

        return gson.toJson(data);
    }
}
