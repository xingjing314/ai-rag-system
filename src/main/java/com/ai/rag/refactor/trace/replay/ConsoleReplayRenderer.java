package com.ai.rag.refactor.trace.replay;

import java.util.List;

public class ConsoleReplayRenderer {

    public void render(List<ReplayFrame> frames) {

        System.out.println("\n========== TRACE REPLAY ==========");

        for (ReplayFrame f : frames) {

            System.out.println(
                    "[" + f.index() + "] "
                            + f.step()
                            + " | "
                            + f.phase()
                            + " | cost=" + f.costMs() + "ms"
            );

            if (f.input() != null) {
                System.out.println("  INPUT : " + f.input());
            }

            if (f.output() != null) {
                System.out.println("  OUTPUT: " + f.output());
            }

            System.out.println("--------------------------------");
        }

        System.out.println("========== END REPLAY ==========\n");
    }
}