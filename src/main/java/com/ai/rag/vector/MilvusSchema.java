package com.ai.rag.vector;

import io.milvus.v2.client.MilvusClientV2;
import io.milvus.v2.common.DataType;
import io.milvus.v2.common.IndexParam;
import io.milvus.v2.service.collection.request.AddFieldReq;
import io.milvus.v2.service.collection.request.CreateCollectionReq;

import java.util.Collections;

public class MilvusSchema {

    public static final String COLLECTION_NAME = "rag_chunks";
    public static final String ID_FIELD = "id";
    public static final String VECTOR_FIELD = "vector";
    public static final String TEXT_FIELD = "text";
    public static final int VECTOR_DIM = 1024;

    public static void createCollection() {
        MilvusClientV2 client = MilvusConnection.getClient();

        CreateCollectionReq.CollectionSchema schema = client.createSchema();

        schema.addField(
                AddFieldReq.builder()
                        .fieldName(ID_FIELD)
                        .dataType(DataType.VarChar)
                        .isPrimaryKey(Boolean.TRUE)
                        .autoID(Boolean.FALSE)
                        .maxLength(100)
                        .description("chunk id")
                        .build()
        );

        schema.addField(
                AddFieldReq.builder()
                        .fieldName(VECTOR_FIELD)
                        .dataType(DataType.FloatVector)
                        .dimension(VECTOR_DIM)
                        .description("bge-m3 embedding vector")
                        .build()
        );

        schema.addField(
                AddFieldReq.builder()
                        .fieldName(TEXT_FIELD)
                        .dataType(DataType.VarChar)
                        .maxLength(4096)
                        .description("original chunk text")
                        .build()
        );

        IndexParam indexParam = IndexParam.builder()
                .fieldName(VECTOR_FIELD)
                .metricType(IndexParam.MetricType.COSINE)
                .build();

        CreateCollectionReq request = CreateCollectionReq.builder()
                .collectionName(COLLECTION_NAME)
                .collectionSchema(schema)
                .indexParams(Collections.singletonList(indexParam))
                .build();

        client.createCollection(request);

        System.out.println("[Milvus] collection created: " + COLLECTION_NAME);
    }
}