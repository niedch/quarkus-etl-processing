package ai.labs.etl.test;

import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.output.Response;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.annotation.Priority;
import jakarta.enterprise.inject.Alternative;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.stream.Collectors;

@Alternative
@Priority(1)
@ApplicationScoped
public class StubEmbeddingModel implements EmbeddingModel {

    private static final int DIMENSION = 768;

    @Override
    public Response<List<Embedding>> embedAll(List<TextSegment> textSegments) {
        List<Embedding> embeddings = textSegments.stream()
                .map(segment -> generateEmbedding(segment.text()))
                .collect(Collectors.toList());
        return Response.from(embeddings);
    }

    @Override
    public int dimension() {
        return DIMENSION;
    }

    private Embedding generateEmbedding(String text) {
        float[] vector = new float[DIMENSION];
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(text.getBytes(StandardCharsets.UTF_8));

            for (int i = 0; i < DIMENSION; i++) {
                int byteIndex = i % hash.length;
                int shift = (i / hash.length) % 4;
                float value = (float) (hash[byteIndex] >> shift) / 128.0f;
                vector[i] = value;
            }

            for (int i = 0; i < hash.length && i < DIMENSION; i++) {
                vector[i] = (float) hash[i] / 128.0f;
            }
        } catch (Exception e) {
            for (int i = 0; i < DIMENSION; i++) {
                vector[i] = 0.01f;
            }
        }

        normalize(vector);
        return Embedding.from(vector);
    }

    private void normalize(float[] vector) {
        float sum = 0.0f;
        for (float v : vector) {
            sum += v * v;
        }
        float norm = (float) Math.sqrt(sum);
        if (norm > 0) {
            for (int i = 0; i < vector.length; i++) {
                vector[i] /= norm;
            }
        }
    }
}