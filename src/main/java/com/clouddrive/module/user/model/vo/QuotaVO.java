package com.clouddrive.module.user.model.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class QuotaVO {

	private Long totalQuota;
	private Long usedQuota;
	private Long remainingQuota;
}
