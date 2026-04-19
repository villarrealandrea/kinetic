package com.kinetic.docproc.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class ProcessStateMachineTest {

    @Test
    void pendingToRunningValid() {
        ProcessStateMachine.validateTransition(ProcessStatus.PENDING, ProcessStatus.RUNNING);
    }

    @Test
    void runningToStoppedValid() {
        ProcessStateMachine.validateTransition(ProcessStatus.RUNNING, ProcessStatus.STOPPED);
    }

    @Test
    void runningToPausedToRunning() {
        ProcessStateMachine.validateTransition(ProcessStatus.RUNNING, ProcessStatus.PAUSED);
        ProcessStateMachine.validateTransition(ProcessStatus.PAUSED, ProcessStatus.RUNNING);
    }

    @Test
    void completedIsTerminal() {
        assertThat(ProcessStateMachine.isTerminal(ProcessStatus.COMPLETED)).isTrue();
        assertThat(ProcessStateMachine.isTerminal(ProcessStatus.RUNNING)).isFalse();
    }

    @Test
    void invalidTransitionThrows() {
        assertThatThrownBy(() -> ProcessStateMachine.validateTransition(ProcessStatus.COMPLETED, ProcessStatus.RUNNING))
                .isInstanceOf(IllegalStateException.class);
    }
}
