package com.ai.rag.vector;

import io.milvus.v2.client.ConnectConfig;
import io.milvus.v2.client.MilvusClientV2;

public class MilvusConnection {

    private static MilvusClientV2 client;

    private MilvusConnection() {
    }

    public static MilvusClientV2 getClient() {
        if (client == null) {
            ConnectConfig config = ConnectConfig.builder()
                    .uri("http://localhost:19530")
                    .token("root:Milvus")
                    .build();

            client = new MilvusClientV2(config);
        }

        return client;
    }
}