package com.g2rain.basis.schedule;

import com.g2rain.basis.config.FileProperties;
import com.g2rain.basis.service.FileObjectService;
import com.github.kagkarlsson.scheduler.task.helper.RecurringTask;
import com.github.kagkarlsson.scheduler.task.helper.Tasks;
import com.github.kagkarlsson.scheduler.task.schedule.Schedules;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * db-scheduler：注册暂存文件清理周期任务。
 *
 * @author alpha
 * @since 2026/12/17
 */
@Configuration
public class ScheduleConfiguration {

    private static final String TRANSIENT_CLEANUP = "g2rain-file-transient-cleanup";

    /**
     * 按 cron 清理过期暂存文件。
     *
     * @param fileObjectService 文件服务
     * @param fileProperties    清理 cron 取自 {@code cleanup.cron}
     * @return 周期任务
     */
    @Bean
    public RecurringTask<Void> fileTransientCleanupTask(FileObjectService fileObjectService,
                                                        FileProperties fileProperties) {
        return Tasks.recurring(TRANSIENT_CLEANUP, Schedules.cron(fileProperties.getCleanup().getCron()))
            .execute((_, _) -> fileObjectService.cleanupExpiredTransient());
    }
}
