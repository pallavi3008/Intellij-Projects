package in.railways.blockplanner.service.api.rest.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CorridorDtos {

    private CorridorDtos() {}

    public record CorridorSectionSummary(
            @JsonProperty("section_id") String sectionId,
            @JsonProperty("from_station_code") String fromStationCode,
            @JsonProperty("to_station_code") String toStationCode,
            @JsonProperty("line_id") String lineId,
            @JsonProperty("start_meter") int startMeter,
            @JsonProperty("end_meter") int endMeter,
            @JsonProperty("electrified") boolean electrified) {}

    public record OheElementarySectionSummary(
            @JsonProperty("elementary_section_id") String elementarySectionId,
            @JsonProperty("substation_code") String substationCode,
            @JsonProperty("covered_section_ids") List<String> coveredSectionIds) {}

    public record CorridorSummary(
            @JsonProperty("corridor_code") String corridorCode,
            @JsonProperty("division_code") String divisionCode,
            @JsonProperty("display_name") String displayName,
            @JsonProperty("topology_version") String topologyVersion,
            @JsonProperty("source_timezone") String sourceTimezone,
            @JsonProperty("sections") List<CorridorSectionSummary> sections,
            @JsonProperty("ohe_elementary_sections")
                    List<OheElementarySectionSummary> oheElementarySections) {}

    public record CorridorPage(
            @JsonProperty("mode") ApiEnums.OperationalMode mode,
            @JsonProperty("page") int page,
            @JsonProperty("size") int size,
            @JsonProperty("total_elements") long totalElements,
            @JsonProperty("total_pages") int totalPages,
            @JsonProperty("items") List<CorridorSummary> items) {}
}
