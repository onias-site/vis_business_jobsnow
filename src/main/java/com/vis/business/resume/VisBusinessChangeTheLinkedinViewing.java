package com.vis.business.resume;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.especifications.db.crud.CcpGetEntityId;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.process.CcpProcessStatusDefault;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.jn.utils.JnDeleteKeysFromCache;
import com.vis.entities.VisEntityAllowLinkedinViewing;
import com.vis.entities.VisEntityResume;

/**
 * The checkbox of the screen "Meus dados > Rankings" (since 2026-12-10): shows or hides, in the rankings of the resumes,
 * the LinkedIn address of the resume of the logged-in user, by writing {@code vis_allow_linkedin_viewing} (asynchronous):
 * the address enters it to be shown and leaves it to be hidden. The resume is read by id (FSED): an inactive resume answers
 * 301 and a missing one 404, and nothing is written.
 */
public class VisBusinessChangeTheLinkedinViewing implements CcpBusiness {

	/** What the user does with the viewing of the address. */
	private final VisLinkedinViewingChanges change;

	/**
	 * Keeps what the user does with the viewing of the address.
	 * @param change show or hide the address
	 */
	public VisBusinessChangeTheLinkedinViewing(VisLinkedinViewingChanges change) {
		this.change = change;
	}

	/**
	 * Shows or hides the LinkedIn address of the resume of the user.
	 * @param json the session of the user, with their e-mail
	 * @return the same json
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		String email = json.getAsString(JnJsonCommonsFields.email);
		CcpJsonRepresentation resumeKey = CcpOtherConstants.EMPTY_JSON.put(VisEntityResume.Fields.email, email);
		CcpEntity inactiveResume = VisEntityResume.ENTITY.getTwinEntity();
		// an inactive resume answers 301, a missing one 404
		CcpJsonRepresentation resultingData = new CcpGetEntityId(resumeKey)
		.toBeginProcedureAnd()
			.ifThisIdIsPresentInEntity(inactiveResume).returnStatus(CcpProcessStatusDefault.REDIRECT).and()
			.ifThisIdIsNotPresentInEntity(VisEntityResume.ENTITY).returnStatus(CcpProcessStatusDefault.NOT_FOUND).and()
			.loadThisIdFromEntity(VisEntityResume.ENTITY)
			.andFinally(CcpEntity.JsonFieldNames._entities)
		.endThisProcedureRetrievingTheResultingData(this, CcpOtherConstants.DO_NOTHING, CcpOtherConstants.DO_NOTHING, JnDeleteKeysFromCache.INSTANCE)
		;
		CcpJsonRepresentation storedRecords = resultingData.getInnerJson(CcpEntity.JsonFieldNames._entities);
		CcpJsonRepresentation resume = storedRecords.getInnerJson(VisEntityResume.ENTITY);
		String linkedinAddress = resume.getAsString(VisEntityResume.Fields.linkedinAddress);
		CcpJsonRepresentation allowKey = CcpOtherConstants.EMPTY_JSON.put(VisEntityAllowLinkedinViewing.Fields.linkedinAddress, linkedinAddress);
		this.change.change(allowKey);
		return json;
	}
}
