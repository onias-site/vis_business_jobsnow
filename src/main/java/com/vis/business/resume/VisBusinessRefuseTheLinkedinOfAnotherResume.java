package com.vis.business.resume;

import java.util.List;

import com.ccp.business.CcpBusiness;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.flow.CcpErrorFlowDisturb;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.vis.entities.VisEntityResumeLinkedin;
import com.vis.status.VisProcessStatusResumeLinkedin;

/**
 * Step of {@code VisServiceResume.Save} run when the LinkedIn address of the resume is in {@link VisEntityResumeLinkedin}
 * (its record, placed under {@code _entities}, holds the hashes of the e-mails of the resumes that use it): when some
 * e-mail there is not the one of the resume being saved, the address belongs to another resume and the flow ends with
 * {@code linkedinAlreadyUsed} (409). A LinkedIn address belongs to a single resume (since 2026-12-10). The address read
 * by id is what the online save is allowed to do (OQL).
 */
public class VisBusinessRefuseTheLinkedinOfAnotherResume implements CcpBusiness {

	/** The single instance: the class keeps no state. */
	public final static VisBusinessRefuseTheLinkedinOfAnotherResume INSTANCE = new VisBusinessRefuseTheLinkedinOfAnotherResume();

	private VisBusinessRefuseTheLinkedinOfAnotherResume() {}

	/**
	 * Refuses the LinkedIn address used by the resume of another e-mail.
	 * @param jsonAfterTheSteps the json of the procedure (the resume, with the e-mail readable or already hashed)
	 * @return the same json, when the address is used only by this resume
	 * @throws CcpErrorFlowDisturb with {@code linkedinAlreadyUsed} when another resume uses it
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation jsonAfterTheSteps) {
		CcpJsonRepresentation foundRecords = jsonAfterTheSteps.getInnerJson(CcpEntity.JsonFieldNames._entities);
		CcpJsonRepresentation addressRecord = foundRecords.getInnerJson(VisEntityResumeLinkedin.ENTITY);
		List<String> emails = addressRecord.getAsStringList(VisEntityResumeLinkedin.Fields.emails);
		CcpJsonRepresentation resumeWithHashedEmail = VisResumeEmails.withHashedEmail(jsonAfterTheSteps);
		String hashedEmail = resumeWithHashedEmail.getAsString(JnJsonCommonsFields.email);
		boolean usedOnlyByThisResume = emails.stream().allMatch(email -> email.equals(hashedEmail));

		if(usedOnlyByThisResume) {
			return jsonAfterTheSteps;
		}

		throw new CcpErrorFlowDisturb(jsonAfterTheSteps, VisProcessStatusResumeLinkedin.linkedinAlreadyUsed);
	}
}
