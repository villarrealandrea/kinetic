package com.kinetic.docproc.domain;

import java.util.EnumSet;
import java.util.Set;

/**
 * Valid lifecycle transitions for an analysis process.
 */
public final class ProcessStateMachine {

    private ProcessStateMachine() {}

    private static final Set<ProcessStatus> TERMINAL =
            EnumSet.of(ProcessStatus.COMPLETED, ProcessStatus.FAILED, ProcessStatus.STOPPED);

    public static boolean isTerminal(ProcessStatus status) {
        return TERMINAL.contains(status);
    }

    /** When a worker picks up a queued task. */
    public static boolean canBeginExecution(ProcessStatus current) {
        return current == ProcessStatus.PENDING;
    }

    public static boolean canStop(ProcessStatus current) {
        return current == ProcessStatus.RUNNING || current == ProcessStatus.PAUSED;
    }

    public static boolean canPause(ProcessStatus current) {
        return current == ProcessStatus.RUNNING;
    }

    public static boolean canResume(ProcessStatus current) {
        return current == ProcessStatus.PAUSED;
    }

    public static void validateTransition(ProcessStatus from, ProcessStatus to) {
        if (from == to) {
            return;
        }
        boolean ok =
                switch (from) {
                    case PENDING -> to == ProcessStatus.RUNNING || to == ProcessStatus.FAILED;
                    case RUNNING ->
                            to == ProcessStatus.PAUSED
                                    || to == ProcessStatus.COMPLETED
                                    || to == ProcessStatus.FAILED
                                    || to == ProcessStatus.STOPPED;
                    case PAUSED ->
                            to == ProcessStatus.RUNNING
                                    || to == ProcessStatus.STOPPED
                                    || to == ProcessStatus.FAILED;
                    case COMPLETED, FAILED, STOPPED -> false;
                };
        if (!ok) {
            throw new IllegalStateException("Invalid transition " + from + " -> " + to);
        }
    }
}
