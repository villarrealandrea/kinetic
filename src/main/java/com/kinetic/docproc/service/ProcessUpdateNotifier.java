package com.kinetic.docproc.service;

import java.util.UUID;

public interface ProcessUpdateNotifier {

    void notifyProcessUpdated(UUID processId);
}
