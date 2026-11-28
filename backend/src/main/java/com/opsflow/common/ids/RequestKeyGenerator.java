package com.opsflow.common.ids;

/**
 * Generates unique, human-readable service request keys (e.g. OPS-2026-00001).
 */
public interface RequestKeyGenerator {

    String nextKey();
}
