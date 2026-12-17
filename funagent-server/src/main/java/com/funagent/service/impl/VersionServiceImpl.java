package com.funagent.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.funagent.dto.result.admin.VersionResult;
import com.funagent.service.VersionService;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class VersionServiceImpl implements VersionService {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZoneId.systemDefault());
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Override
    public List<VersionResult> getVersion() {
        List<VersionResult> list = new ArrayList<>();
        try {
            ClassPathResource resource = new ClassPathResource("versions.json");
            if (!resource.exists()) {
                log.warn("versions.json not found on classpath");
                return list;
            }
            List<VersionJsonEntry> entries =
                    OBJECT_MAPPER.readValue(
                            resource.getInputStream(),
                            new TypeReference<List<VersionJsonEntry>>() {});
            for (VersionJsonEntry e : entries) {
                if (e.getVersion() == null) {
                    continue;
                }
                String releaseDate = null;
                if (e.getReleaseTime() != null) {
                    releaseDate =
                            DATE_FORMAT.format(
                                    Instant.ofEpochMilli(e.getReleaseTime()));
                }
                list.add(
                        VersionResult.builder()
                                .version(e.getVersion())
                                .releaseDate(releaseDate)
                                .releaseTime(e.getReleaseTime())
                                .releaseNotes(e.getReleaseNotes())
                                .build());
            }
            list.sort(
                    Comparator.comparing(
                                    VersionResult::getReleaseTime,
                                    Comparator.nullsLast(Comparator.reverseOrder())));
        } catch (Exception e) {
            log.error("Failed to read versions.json", e);
        }
        return list;
    }
}
