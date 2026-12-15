package com.aicompute.compute.domain;

import java.io.Serializable;
import java.time.LocalDateTime;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;
import javax.persistence.Version;

import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;

import lombok.Getter;
import lombok.Setter;

/**
 * 会员收藏的机型（同一会员同一机型仅一条）。
 */
@Getter
@Setter
@Entity
@Table(name = "compute_favorite",
		uniqueConstraints = @UniqueConstraint(name = "uk_compute_favorite_member_model", columnNames = { "member_account_id",
				"model_id" }))
@DynamicInsert(true)
@DynamicUpdate(true)
public class ComputeFavorite implements Serializable {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "id", length = 32)
	private String id;

	@Column(name = "member_account_id", length = 32)
	private String memberAccountId;

	@Column(name = "model_id", length = 32)
	private String modelId;

	private LocalDateTime createTime;

	@Version
	private Long version;

}
