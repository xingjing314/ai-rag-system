package com.ai.rag.refactor.demo;

import com.ai.rag.refactor.builder.RagBuilder;
import com.ai.rag.refactor.facade.RagFacade;
import com.ai.rag.refactor.model.RagResponse;
import com.ai.rag.refactor.trace.RagTraceEvent;
import com.ai.rag.refactor.trace.RepositoryTraceSink;
import com.ai.rag.refactor.trace.repository.InMemoryTraceRepository;
import com.ai.rag.refactor.trace.repository.TraceRepository;
import com.ai.rag.refactor.trace.replay.ConsoleReplayRenderer;
import com.ai.rag.refactor.trace.replay.TraceReplayService;
import com.ai.rag.refactor.trace.RagStep;
import com.ai.rag.refactor.trace.query.TraceQueryService;
import com.ai.rag.refactor.trace.metrics.TraceMetrics;
import com.ai.rag.refactor.trace.metrics.TraceMetricsService;
import java.util.List;

public class TestRagFacade {

    public static void main(String[] args) {

        String question = "什么是信息化？";

        // 1. 创建 TraceRepository
        // 用来保存本次 RAG 执行过程中的所有 TraceEvent
        TraceRepository traceRepository = new InMemoryTraceRepository();

        // 2. 通过 RagBuilder 构建 RAG 系统
        // RepositoryTraceSink 会把 TraceEvent 写入 traceRepository
        RagFacade ragFacade = new RagBuilder()
                .withTraceSink(new RepositoryTraceSink(traceRepository))
                .build();

        // 3. 执行 RAG 问答
        RagResponse response = ragFacade.ask(question);

        // 4. 打印 RAG 返回结果
        System.out.println("\n========== RAG RESPONSE ==========");

        System.out.println("TRACE ID:");
        System.out.println(response.context().traceId());

        System.out.println("\nQUESTION:");
        System.out.println(response.context().question());

        System.out.println("\nCONTEXTS:");
        for (int i = 0; i < response.context().contexts().size(); i++) {
            System.out.println("---- context " + (i + 1) + " ----");
            System.out.println(response.context().contexts().get(i));
        }

        System.out.println("\nPROMPT:");
        System.out.println(response.context().prompt());

        System.out.println("\nANSWER:");
        System.out.println(response.answer());

        // 5. 直接从 Repository 中查看原始 TraceEvent
        System.out.println("\n========== TRACE EVENTS FROM REPOSITORY ==========");

        List<RagTraceEvent> events =
                traceRepository.findByTraceId(response.context().traceId());

        for (RagTraceEvent event : events) {
            System.out.println(
                    event.phase()
                            + " | "
                            + event.step()
                            + " | cost="
                            + event.costMs()
                            + "ms"
            );
        }

        // 6. 使用 TraceReplayService 回放本次 RAG 执行过程
        TraceReplayService replayService = new TraceReplayService(traceRepository);

        ConsoleReplayRenderer renderer = new ConsoleReplayRenderer();

        renderer.render(
                replayService.replay(response.context().traceId())
        );
        // 7.找出耗时500MS以上的内容覆
        TraceQueryService queryService = new TraceQueryService(traceRepository);

        String traceId = response.context().traceId();

        System.out.println("\n========== TRACE QUERY: LLM_GENERATE ==========");
        for (RagTraceEvent event : queryService.findByStep(traceId, RagStep.LLM_GENERATE)) {
            System.out.println(
                    event.phase()
                            + " | "
                            + event.step()
                            + " | cost="
                            + event.costMs()
                            + "ms"
                            + " | output="
                            + event.outputSummary()
            );
        }

        System.out.println("\n========== TRACE QUERY: SLOW EVENTS >= 500ms ==========");
        for (RagTraceEvent event : queryService.findSlowEvents(traceId, 500)) {
            System.out.println(
                    event.step()
                            + " | "
                            + event.phase()
                            + " | cost="
                            + event.costMs()
                            + "ms"
            );
        }

        System.out.println("\n========== TRACE QUERY: ERRORS ==========");
        List<RagTraceEvent> errors = queryService.findErrors(traceId);
        if (errors.isEmpty()) {
            System.out.println("No errors.");
        } else {
            for (RagTraceEvent event : errors) {
                System.out.println(
                        event.step()
                                + " | error="
                                + event.errorMessage()
                );
            }
        }

        System.out.println("\n========== TRACE QUERY: TOTAL SUCCESS COST ==========");
        System.out.println(queryService.totalSuccessCost(traceId) + "ms");
        //8. 统计指标
        TraceMetricsService metricsService = new TraceMetricsService(traceRepository);

        TraceMetrics metrics = metricsService.calculate(response.context().traceId());

        System.out.println("\n========== TRACE METRICS ==========");

        System.out.println("traceId = " + metrics.traceId());
        System.out.println("totalCost = " + metrics.totalCostMs() + "ms");
        System.out.println("slowestStep = " + metrics.slowestStep());
        System.out.println("slowestCost = " + metrics.slowestCostMs() + "ms");

        System.out.println("\nCOST BY STEP:");
        metrics.costByStep().forEach((step, cost) -> {
            System.out.println(step + " = " + cost + "ms");
        });
    }
}