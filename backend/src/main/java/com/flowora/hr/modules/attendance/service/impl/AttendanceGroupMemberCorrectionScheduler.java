package com.flowora.hr.modules.attendance.service.impl;

import com.flowora.hr.modules.attendance.integration.AttendanceSystemActorGateway;
import com.flowora.hr.modules.attendance.service.AttendanceGroupMemberCorrectionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "flowora.scheduling.enabled", havingValue = "true", matchIfMissing = true)
public class AttendanceGroupMemberCorrectionScheduler {
    private static final Logger LOG = LoggerFactory.getLogger(AttendanceGroupMemberCorrectionScheduler.class);
    private final AttendanceGroupMemberCorrectionService correctionService;
    private final ObjectProvider<AttendanceSystemActorGateway> actorGatewayProvider;

    public AttendanceGroupMemberCorrectionScheduler(AttendanceGroupMemberCorrectionService correctionService,
                                                    ObjectProvider<AttendanceSystemActorGateway> actorGatewayProvider) {
        this.correctionService = correctionService;
        this.actorGatewayProvider = actorGatewayProvider;
    }

    @Scheduled(cron = "${flowora.attendance.group-member-correction-cron:0 30 1 * * *}",
            zone = "${flowora.scheduling.zone:Asia/Shanghai}")
    public void correct() {
        AttendanceSystemActorGateway gateway = actorGatewayProvider.getIfAvailable();
        if (gateway == null) {
            LOG.warn("考勤组成员快照定时校正跳过，系统操作人契约未装配");
            return;
        }
        correctionService.refreshEnabledGroups(gateway.systemOperatorId("ATTENDANCE_GROUP_MEMBER_CORRECTION"));
    }
}
