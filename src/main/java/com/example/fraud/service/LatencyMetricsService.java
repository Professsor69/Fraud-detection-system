package com.example.fraud.service;

import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Lock-free ring buffer recording REST API latency samples (in nanoseconds)
 * to report live median (p50), p95, and mean latency metrics.
 */
@Service
public class LatencyMetricsService {

    private static final int BUFFER_SIZE = 2048;
    private final long[] samplesNanos = new long[BUFFER_SIZE];
    private final AtomicInteger writeIndex = new AtomicInteger(0);
    private final AtomicLong totalRequests = new AtomicLong(0);

    public void recordLatencyNanos(long nanos) {
        int idx = Math.floorMod(writeIndex.getAndIncrement(), BUFFER_SIZE);
        samplesNanos[idx] = Math.max(0L, nanos);
        totalRequests.incrementAndGet();
    }

    public long getTotalRequests() {
        return totalRequests.get();
    }

    public double getMedianMs() {
        double[] sorted = snapshotSortedMs();
        if (sorted.length == 0) {
            return 0.0;
        }
        int mid = sorted.length / 2;
        double val = (sorted.length % 2 == 0)
                ? (sorted[mid - 1] + sorted[mid]) / 2.0
                : sorted[mid];
        return round2(val);
    }

    public double getP95Ms() {
        double[] sorted = snapshotSortedMs();
        if (sorted.length == 0) {
            return 0.0;
        }
        int idx = Math.min(sorted.length - 1, (int) Math.ceil(sorted.length * 0.95) - 1);
        return round2(sorted[idx]);
    }

    public double getAverageMs() {
        double[] sorted = snapshotSortedMs();
        if (sorted.length == 0) {
            return 0.0;
        }
        double sum = 0.0;
        for (double v : sorted) {
            sum += v;
        }
        return round2(sum / sorted.length);
    }

    private double[] snapshotSortedMs() {
        long count = Math.min(totalRequests.get(), BUFFER_SIZE);
        if (count == 0) {
            return new double[0];
        }
        int n = (int) count;
        double[] copy = new double[n];
        for (int i = 0; i < n; i++) {
            copy[i] = samplesNanos[i] / 1_000_000.0;
        }
        Arrays.sort(copy);
        return copy;
    }

    private static double round2(double val) {
        return Math.round(val * 100.0) / 100.0;
    }
}
