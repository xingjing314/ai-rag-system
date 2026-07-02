package com.ai.rag.vector;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import io.milvus.v2.client.MilvusClientV2;
import io.milvus.v2.service.vector.request.InsertReq;
import io.milvus.v2.service.vector.request.SearchReq;
import io.milvus.v2.service.vector.request.data.FloatVec;
import io.milvus.v2.service.vector.response.SearchResp;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class MilvusVectorStore implements VectorStore {

    private final MilvusClientV2 client;
    private final Gson gson = new Gson();

    public MilvusVectorStore() {
        this.client = MilvusConnection.getClient();
    }

    @Override
    public void insert(String id, List<Float> vector, String text) {

        JsonObject row = new JsonObject();

        row.addProperty(MilvusSchema.ID_FIELD, id);
        row.add(MilvusSchema.VECTOR_FIELD, gson.toJsonTree(vector));
        row.addProperty(MilvusSchema.TEXT_FIELD, text);

        InsertReq request = InsertReq.builder()
                .collectionName(MilvusSchema.COLLECTION_NAME)
                .data(Collections.singletonList(row))
                .build();

        client.insert(request);

        System.out.println("[Milvus] inserted chunk: " + id);
    }

    @Override
    public List<String> search(List<Float> queryVector, int topK) {

        SearchReq request = SearchReq.builder()
                .collectionName(MilvusSchema.COLLECTION_NAME)
                .annsField(MilvusSchema.VECTOR_FIELD)
                .topK(topK)
                .outputFields(List.of(
                        MilvusSchema.ID_FIELD,
                        MilvusSchema.TEXT_FIELD
                ))
                .data(Collections.singletonList(new FloatVec(queryVector)))
                .build();

        SearchResp response = client.search(request);

        List<String> chunks = new ArrayList<>();

        List<List<SearchResp.SearchResult>> searchResults = response.getSearchResults();

        for (List<SearchResp.SearchResult> resultGroup : searchResults) {
            for (SearchResp.SearchResult result : resultGroup) {

                Map<String, Object> entity = result.getEntity();

                Object text = entity.get(MilvusSchema.TEXT_FIELD);

                if (text != null) {
                    chunks.add(text.toString());
                }
            }
        }

        return chunks;
    }
}