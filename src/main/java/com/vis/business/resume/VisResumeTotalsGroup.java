package com.vis.business.resume;

import java.util.LinkedHashMap;
import java.util.Map;

import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityMetaData;
import com.vis.entities.VisEntityJobPosting;
import com.vis.entities.VisEntityViewedResume;
import com.vis.entities.VisEntityVirtualResumeJobPostingTotals;
import com.vis.entities.VisEntityVirtualResumeViewsTotals;

/**
 * The single groups of {@code jn_grouper} with one counter per resume, whose key is the id of the resume in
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

		CcpJsonRepresentation getCombination() {
			return VisEntityVirtualResumeViewsTotals.getCombination();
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

		CcpJsonRepresentation getCombination() {
			return VisEntityVirtualResumeJobPostingTotals.getCombination();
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
	 * The values of the parent of the group.
	 * @return the combination
	 */
	abstract CcpJsonRepresentation getCombination();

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
	 * The id of the parent of the group.
	 * @return the parent id
	 */
	public String getParentId() {
		CcpEntity parentEntity = this.getParentEntity();
		CcpJsonRepresentation combination = this.getCombination();
		String parentId = parentEntity.calculateId(combination);
		return parentId;
	}

	/**
	 * The values of the only parent, by its id, as {@code JnGroupers} receives them.
	 * @return the parent
	 */
	public Map<String, CcpJsonRepresentation> getParents() {
		String parentId = this.getParentId();
		CcpJsonRepresentation combination = this.getCombination();
		Map<String, CcpJsonRepresentation> parents = new LinkedHashMap<>();
		parents.put(parentId, combination);
		return parents;
	}
}
