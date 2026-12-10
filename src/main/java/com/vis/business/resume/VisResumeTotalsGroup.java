package com.vis.business.resume;

import java.util.LinkedHashMap;
import java.util.Map;

import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.especifications.db.utils.entity.decorators.enums.CcpEntityExpurgableOptions;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityMetaData;
import com.vis.entities.VisEntityJobPosting;
import com.vis.entities.VisEntityViewedResume;
import com.vis.entities.VisEntityVirtualResumeJobPostingTotals;
import com.vis.entities.VisEntityVirtualResumeViewsTotals;

/**
 * The groups of {@code jn_grouper} with one counter per resume, one group per month (since 2026-12-10), whose key is the id of the resume in
 * {@code vis_resume} or, while its viewing is allowed ({@code vis_allow_linkedin_viewing}), its LinkedIn address: the
 * insert and the delete of an address replace the keys in every one of them ({@link VisResumeTotals}).
 */
public enum VisResumeTotalsGroup {
	/** The views of each resume, each recruiter once ({@link VisEntityVirtualResumeViewsTotals}). */
	views {
		CcpEntity getParentEntity() {
			return VisEntityVirtualResumeViewsTotals.ENTITY;
		}

		CcpEntity getChildEntity() {
			return VisEntityViewedResume.ENTITY;
		}

		CcpJsonRepresentation getCombination(String monthYear) {
			return VisEntityVirtualResumeViewsTotals.getCombination(monthYear);
		}
	},
	/** The job postings that found each resume ({@link VisEntityVirtualResumeJobPostingTotals}). */
	jobPostings {
		CcpEntity getParentEntity() {
			return VisEntityVirtualResumeJobPostingTotals.ENTITY;
		}

		CcpEntity getChildEntity() {
			return VisEntityJobPosting.ENTITY;
		}

		CcpJsonRepresentation getCombination(String monthYear) {
			return VisEntityVirtualResumeJobPostingTotals.getCombination(monthYear);
		}
	},
	;

	/**
	 * The virtual entity whose id names the group.
	 * @return the parent entity
	 */
	abstract CcpEntity getParentEntity();

	/**
	 * The entity whose records are counted.
	 * @return the child entity
	 */
	abstract CcpEntity getChildEntity();

	/**
	 * The values of the parent of the group of a month.
	 * @param monthYear the month, as {@code yyyyMM}
	 * @return the combination
	 */
	abstract CcpJsonRepresentation getCombination(String monthYear);

	/**
	 * The current month, as {@code yyyyMM}: the month of the group that the rankings read and that the changes of a
	 * resume (deactivation, reactivation, delete, viewing of the LinkedIn allowed or not) reach.
	 * @return the current month
	 */
	public static String getCurrentMonth() {
		String currentMonth = CcpEntityExpurgableOptions.monthly.getFormattedDate();
		return currentMonth;
	}

	/**
	 * The kind of group: the name of the parent entity.
	 * @return the parent name
	 */
	public String getParentName() {
		CcpEntity parentEntity = this.getParentEntity();
		CcpEntityMetaData parentDetails = parentEntity.getEntityMetaData();
		return parentDetails.entityName;
	}

	/**
	 * The name of the entity whose records are counted.
	 * @return the child name
	 */
	public String getChildName() {
		CcpEntity childEntity = this.getChildEntity();
		CcpEntityMetaData childDetails = childEntity.getEntityMetaData();
		return childDetails.entityName;
	}

	/**
	 * The id of the parent of the group of a month.
	 * @param monthYear the month, as {@code yyyyMM}
	 * @return the parent id
	 */
	public String getParentId(String monthYear) {
		CcpEntity parentEntity = this.getParentEntity();
		CcpJsonRepresentation combination = this.getCombination(monthYear);
		String parentId = parentEntity.calculateId(combination);
		return parentId;
	}

	/**
	 * The values of the parent of the group of a month, by its id, as {@code JnGroupers} receives them.
	 * @param monthYear the month, as {@code yyyyMM}
	 * @return the parent
	 */
	public Map<String, CcpJsonRepresentation> getParents(String monthYear) {
		String parentId = this.getParentId(monthYear);
		CcpJsonRepresentation combination = this.getCombination(monthYear);
		Map<String, CcpJsonRepresentation> parents = new LinkedHashMap<>();
		parents.put(parentId, combination);
		return parents;
	}
}
