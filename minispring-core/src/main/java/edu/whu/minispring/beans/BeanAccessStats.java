package edu.whu.minispring.beans;
/** Immutable point-in-time snapshot. */
public record BeanAccessStats(long totalRequests, long successfulRequests, long failedRequests) {}
