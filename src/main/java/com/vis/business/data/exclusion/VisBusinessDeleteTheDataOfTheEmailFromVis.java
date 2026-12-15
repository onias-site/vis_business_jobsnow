package com.vis.business.data.exclusion;

import com.jn.business.data.exclusion.JnBusinessDeleteTheDataOfTheEmail;
import com.vis.entities.VisEntityJobPostingEmailRecipient;
import com.vis.entities.VisEntityRecruiter;
import com.vis.entities.VisEntityRecruiterFirstEmail;
import com.vis.entities.VisEntityRecruiterResumes;
import com.vis.entities.VisEntityRecruiterSignUpReturn;
import com.vis.entities.VisEntityRecruiterUnsubscribed;
import com.vis.entities.VisEntityResume;
import com.vis.entities.VisEntityResumeRestriction;

/**
 * Subscriber of the delete of {@code jn_data_exclusion_request_pending} (through {@code jn_write_event_subscribers}), that
 * is, of the exclusion of the data of an e-mail confirmed by its owner: deletes the e-mail from every entity of vis whose
 * only primary key field is {@code email}, main and twin sides (the recruiter, inactivated by the suppression that the
 * exclusion writes first, is deleted from {@code vis_inactive_recruiter}). Runs in the consumer of the messaging.
 */
public class VisBusinessDeleteTheDataOfTheEmailFromVis extends JnBusinessDeleteTheDataOfTheEmail {

	/** Names the entities of vis. */
	public VisBusinessDeleteTheDataOfTheEmailFromVis() {
		super(
				VisEntityJobPostingEmailRecipient.ENTITY,
				VisEntityRecruiter.ENTITY,
				VisEntityRecruiterFirstEmail.ENTITY,
				VisEntityRecruiterResumes.ENTITY,
				VisEntityRecruiterSignUpReturn.ENTITY,
				VisEntityRecruiterUnsubscribed.ENTITY,
				VisEntityResume.ENTITY,
				VisEntityResumeRestriction.ENTITY
				);
	}
}
