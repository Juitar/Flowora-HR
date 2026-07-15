package com.flowora.hr.modules.system.service;
import com.flowora.hr.modules.system.entity.SysJob;
public interface SystemJobService { void trigger(SysJob job, String triggerType); }
