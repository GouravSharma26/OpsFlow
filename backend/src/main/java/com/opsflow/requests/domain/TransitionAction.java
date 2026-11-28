package com.opsflow.requests.domain;

public enum TransitionAction {
    START_PROGRESS,
    WAIT_FOR_REQUESTER,
    RESUME_PROGRESS,
    RESOLVE,
    CLOSE,
    REOPEN,
    CANCEL
}
