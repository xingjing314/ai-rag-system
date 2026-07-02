package com.ai.rag.refactor.trace.replay;

import com.ai.rag.refactor.trace.RagTraceEvent;
import com.ai.rag.refactor.trace.repository.TraceRepository;

import java.util.ArrayList;
import java.util.List;

public class TraceReplayService {

    private final TraceRepository repository;

    public TraceReplayService(TraceRepository repository) {
        this.repository = repository;
    }

    /**
     * 按 TraceEvent 的真实写入顺序回放一次完整 Trace。
     */
    public List<ReplayFrame> replay(String traceId) {

        List<RagTraceEvent> events = new ArrayList<>(
                repository.findByTraceId(traceId)
        );

        List<ReplayFrame> frames = new ArrayList<>();

        int index = 0;

        for (RagTraceEvent event : events) {

            ReplayFrame frame = new ReplayFrame(
                    index++,
                    event.traceId(),
                    event.step(),
                    event.phase(),
                    event.inputSummary(),
                    event.outputSummary(),
                    event.costMs()
            );

            frames.add(frame);
        }

        return frames;
    }
}