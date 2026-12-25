package vn.pims.job;

import vn.pims.entity.ScheduledJob;

/**
 * Ngữ cảnh một lượt chạy, truyền cho handler.
 */
public final class JobContext {
    public final long runId;
    /** Cấu hình job đọc lại tại thời điểm bắt đầu lượt chạy. */
    public final ScheduledJob job;
    public final JobCounters counters;
    private final Runnable checkpoint;

    JobContext(long runId, ScheduledJob job, JobCounters counters, Runnable checkpoint) {
        this.runId = runId;
        this.job = job;
        this.counters = counters;
        this.checkpoint = checkpoint;
    }

    /** Ghi số liệu đã xác nhận và nhịp tim của lượt chạy (gọi sau mỗi lô đã commit). */
    public void checkpoint() {
        checkpoint.run();
    }
}
