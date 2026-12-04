package vn.unipass.mapper;

import java.time.OffsetDateTime;
import java.util.Map;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.unipass.domain.journey.DatasetStats;
import vn.unipass.domain.journey.JourneyRecordRow;
import vn.unipass.domain.journey.ModelCardBody;
import vn.unipass.dto.response.aimodel.JourneyDatasetResponse;
import vn.unipass.dto.response.aimodel.JourneyDatasetRowsResponse;
import vn.unipass.dto.response.aimodel.JourneyModelCardResponse;
import vn.unipass.entity.JourneyDataset;
import vn.unipass.entity.JourneyModelVersion;

/** Datasets, rows and model versions to response DTOs. No logic: sizes and flags are computed by the service. Source: .vibe/UNI-91 SPECS 1.53, 1.55. */
@Mapper(componentModel = "spring")
public interface JourneyModelMapper {

    @Mapping(target = "name", source = "dataset.datasetName")
    @Mapping(target = "source", source = "dataset.source")
    @Mapping(target = "note", source = "dataset.note")
    @Mapping(target = "createdAt", source = "dataset.createdAt")
    @Mapping(target = "builtIn", constant = "false")
    @Mapping(target = "nQueries", source = "stats.nQueries")
    @Mapping(target = "nRows", source = "stats.nRows")
    @Mapping(target = "entitlementCounts", source = "stats.entitlementCounts")
    JourneyDatasetResponse toDatasetResponse(JourneyDataset dataset, DatasetStats stats, boolean enoughData, Integer seed);

    JourneyDatasetRowsResponse.Row toRowResponse(JourneyRecordRow row);

    @Mapping(target = "versionId", source = "version.versionId")
    @Mapping(target = "versionNo", source = "version.versionNo")
    @Mapping(target = "algorithm", source = "version.algorithm")
    @Mapping(target = "datasetId", source = "version.datasetId")
    @Mapping(target = "datasetName", source = "version.datasetName")
    @Mapping(target = "fromDate", source = "version.fromDate")
    @Mapping(target = "toDate", source = "version.toDate")
    @Mapping(target = "label", source = "version.displayName")
    @Mapping(target = "description", source = "version.note")
    @Mapping(target = "trainedAt", source = "version.trainedAt")
    @Mapping(target = "active", source = "version.active")
    @Mapping(target = "modelCode", source = "card.modelCode")
    @Mapping(target = "dataSource", source = "card.dataSource")
    @Mapping(target = "nQueries", source = "card.nQueries")
    @Mapping(target = "nTrain", source = "card.nTrain")
    @Mapping(target = "nTest", source = "card.nTest")
    @Mapping(target = "entitlementCounts", source = "card.entitlementCounts")
    @Mapping(target = "enoughData", source = "card.enoughData")
    @Mapping(target = "warning", source = "card.warning")
    @Mapping(target = "betas", source = "card.betas")
    @Mapping(target = "deltas", source = "card.deltas")
    @Mapping(target = "betaMeaning", source = "card.betaMeaning")
    @Mapping(target = "testMeanLogLikelihood", source = "card.testMeanLogLikelihood")
    @Mapping(target = "metrics", source = "card.metrics")
    @Mapping(target = "sensitivity", source = "card.sensitivity")
    @Mapping(target = "note", source = "card.note")
    @Mapping(target = "config", source = "card.config")
    @Mapping(target = "convergence", source = "card.convergence")
    @Mapping(target = "iterations", source = "card.iterations")
    @Mapping(target = "converged", source = "card.converged")
    @Mapping(target = "fitMillis", source = "card.fitMillis")
    JourneyModelCardResponse toCardResponse(JourneyModelVersion version, ModelCardBody card, String modelVersion, boolean builtIn);

    JourneyModelCardResponse.RankerMetrics toRankerMetrics(ModelCardBody.Metrics metrics);

    Map<String, JourneyModelCardResponse.RankerMetrics> toMetricsMap(Map<String, ModelCardBody.Metrics> metrics);

    Map<String, Map<String, JourneyModelCardResponse.RankerMetrics>> toSensitivityMap(
            Map<String, Map<String, ModelCardBody.Metrics>> sensitivity);
}
