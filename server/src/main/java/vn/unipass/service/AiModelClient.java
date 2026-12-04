package vn.unipass.service;

import java.util.List;
import vn.unipass.domain.journey.DatasetPayload;
import vn.unipass.domain.journey.QueryRecord;
import vn.unipass.domain.journey.TrainOptions;
import vn.unipass.domain.journey.TrainResult;

/**
 * The stateless AI service for the journey-ranking model: it draws, parses and trains and keeps nothing; the server keeps every dataset
 * and model version in its database. Failures surface as AppException. Source: .vibe/UNI-91 SPECS 1.53 to 1.57, Q65 to Q68.
 */
public interface AiModelClient {

    /** The built-in dataset that ships in the AI image, every query, read only. */
    DatasetPayload builtinDataset();

    /** The base model that ships in the AI image: card and weights as JSON, read only. */
    TrainResult builtinModel();

    /** Reads and checks an uploaded CSV and returns its queries. */
    DatasetPayload parseCsv(byte[] csv);

    /** Trains LOGIT on the queries and returns the card and the weights; the options give the split, the step limit, the start and the pull of the common weights; nothing is kept by the service. */
    TrainResult train(List<QueryRecord> queries, String dataSource, TrainOptions options);
}
