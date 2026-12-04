package com.vis.business.resume;

import java.util.List;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.jn.utils.JnLanguage;
import com.vis.entities.VisEntityViewedResume;
import com.vis.json.fields.validation.VisResumeMessageTypes;
import com.vis.json.transformers.VisViewedResumeRecruiterDomain;

/**
 * Tells the owners of the resumes of an e-mail of resumes that their resume was just sent to a recruiter (since
 * 2026-12-03): each owner with a chat in {@code jn_instant_messenger_user} gets a record in {@code vis_resume_message}
 * ({@code resumeSentToRecruiter}), whose save sends it through the user bot ({@code VisYourResumeWasSentToARecruiter}).
 * The text names the domain of the recruiter, or tells that the recruiter is a freelancer (an e-mail of a
 * non-professional domain). Run after the e-mail of resumes of a position and the one of a job posting, for the resumes
 * the e-mail shows; not after the daily e-mail to every recruiter (since 2026-12-03, asked by the user), which sends the
 * same resume to many recruiters a day.
 */
public class VisBusinessTellTheOwnersAboutTheSending implements CcpBusiness {

	/** The single instance: the class keeps no state. */
	public final static VisBusinessTellTheOwnersAboutTheSending INSTANCE = new VisBusinessTellTheOwnersAboutTheSending();

	private VisBusinessTellTheOwnersAboutTheSending() {}

	/** The input of this business. */
	public enum Fields implements CcpJsonFieldName {
		/** The e-mail of the recruiter, as it came. */
		recruiterEmail,
		/** The e-mails (hashes) of the owners of the resumes sent. */
		resumeEmails,
	}

	/**
	 * Saves the message of the sending for each owner with a chat.
	 * @param json the recruiter and the owners
	 * @return the json, as it came
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		List<String> hashedEmails = json.getAsStringList(Fields.resumeEmails);
		boolean noOwner = hashedEmails.isEmpty();
		if(noOwner) {
			return json;
		}
		String recruiterEmail = json.getAsString(Fields.recruiterEmail);
		CcpJsonRepresentation recruiter = CcpOtherConstants.EMPTY_JSON.put(VisEntityViewedResume.Fields.email, recruiterEmail);
		String recruiterDomain = VisViewedResumeRecruiterDomain.INSTANCE.apply(recruiter);
		String freelancerKey = VisViewedResumeRecruiterDomain.Fields.freelancer.getValue();
		boolean freelancer = freelancerKey.equals(recruiterDomain);
		VisResumeOwnerNoticeMessages text = freelancer ? VisResumeOwnerNoticeMessages.resumeSentToFreelancer : VisResumeOwnerNoticeMessages.resumeSentToCompany;
		CcpJsonRepresentation parameters = CcpOtherConstants.EMPTY_JSON.put(VisBusinessTellTheOwnerAboutTheView.Fields.recruiterDomain, recruiterDomain);
		// in Portuguese while the resumes keep no language
		String message = text.getMessage(JnLanguage.portuguese, parameters);
		VisResumeOwnerChats.saveTheMessage(this, hashedEmails, VisResumeMessageTypes.resumeSentToRecruiter, message);
		return json;
	}
}
