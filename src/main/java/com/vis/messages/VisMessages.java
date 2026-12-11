package com.vis.messages;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.jn.business.messages.JnMessageTemplate;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.jn.entities.fields.transformers.JnJsonTransformersFieldsEntityDefault;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.jn.business.messages.JnMessageType;
import com.jn.json.fields.validation.JnJsonInstantMessengerFields;
import com.jn.messages.JnRepeatableMessage;
import com.jn.utils.JnLanguage;
import com.jn.utils.JnSystemProperties;
import com.ccp.business.CcpBusiness;
import com.vis.business.recruiter.resumes.VisBusinessPutResumePreviewInTheEmail;
import com.vis.business.bots.linkedin.VisSupportVerifyLinkedinFields;
import com.vis.entities.VisEntityResume;
import com.vis.entities.VisEntitySkillFixHierarchyPending;
import com.vis.entities.VisEntitySkillPending;
import com.vis.json.fields.validation.VisResumeMessageTypes;
import com.vis.json.fields.validation.VisSkillFixHierarchyTypes;

/**
 * Catalog of the message templates of the vis cost center. Each class name is the template id (topic) of a message;
 * before the message is assembled, {@code JnSendMessageToUser} runs the {@code apply} of the class to prepare the values
 * of the template.
 */
public class VisMessages {

	/**
	 * Email to the user when the request goes to {@code VisEntitySkillFixHierarchyFulfiled}, that is, when the
	 * support bot operator reviewed it, whatever the decisions were. Lists the approved and the rejected items with
	 * the operator's justifications. Repeatable: each review is a new fact, and up to 2026-09-30 the second review
	 * of the same user in the same day was refused as a repetition, which broke the end of the review in the
	 * support bot.
	 */
	public static class VisNotifyUserAboutFulfiledSkillHierarchy implements JnMessageTemplate, JnRepeatableMessage{
		/** The single instance: the class keeps no state. */
		public final static VisNotifyUserAboutFulfiledSkillHierarchy INSTANCE = new VisNotifyUserAboutFulfiledSkillHierarchy();

		private VisNotifyUserAboutFulfiledSkillHierarchy() {}

		/**
		 * Prepares the review summary (see {@code VisSkillFixHierarchyReviewMessage.prepare}).
		 * @param json the fulfilled request
		 * @return the values of the template
		 */
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			CcpJsonRepresentation preparedJson = VisSkillFixHierarchyReviewMessage.prepare(json);
			return preparedJson;
		}
	}
	/**
	 * Notice of a new pending request, to the user by email and to the support bot operator. Returns the json
	 * with the readable email back in {@code email} (the pending entity's transformer left the hash there),
	 * because the message goes to that address and the command sent to the support bot operator
	 * ({@code /fixSkillHierarchy {type} {email} {parent}}) needs it. The items of the request are created by
	 * {@code VisBusinessSkillFixHierarchyCreateItems}, on every save.
	 *
	 * <p>Repeatable: every new request is a new fact, so the notice goes out even if the same user already had
	 * one today (the email) or the same parent within the hour (the command to the operator).
	 */
	public static class VisNotifySupportAndUserAboutPendingSkillHierarchyRequest  implements JnMessageTemplate, JnRepeatableMessage{
		/** The single instance: the class keeps no state. */
		public final static VisNotifySupportAndUserAboutPendingSkillHierarchyRequest INSTANCE = new VisNotifySupportAndUserAboutPendingSkillHierarchyRequest();

		private VisNotifySupportAndUserAboutPendingSkillHierarchyRequest() {}

		/**
		 * Puts back the readable e-mail and adds {@code typeDescription}, {@code skillNames}, the user's
		 * justification escaped for the email ({@code escapedDescription}) and the priority of the ticket of the operator
		 * ({@code /fixSkillHierarchy}: 4).
		 * @param json the pending request
		 * @return the values of the template
		 */
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			CcpJsonRepresentation jsonWithOriginalEmail = json
					.renameField(JnJsonTransformersFieldsEntityDefault.JsonFieldNames.originalEmail, JnJsonCommonsFields.email);

			String languageInTheJson = json.getAsString(JnJsonCommonsFields.language);
			boolean noLanguageInTheJson = languageInTheJson.isEmpty();
			String languageName = noLanguageInTheJson ? JnSystemProperties.INSTANCE.supportLanguage() : languageInTheJson;
			JnLanguage language = JnLanguage.valueOf(languageName);
			VisSkillFixHierarchyTypes type = json.getAsEnum(VisEntitySkillFixHierarchyPending.Fields.type, VisSkillFixHierarchyTypes.class);
			String typeDescription = type.getDescription(language);

			CcpJsonRepresentation jsonWithTypeDescription = jsonWithOriginalEmail.put(JsonFieldNames.typeDescription, typeDescription);
			CcpJsonRepresentation jsonWithSkillNames = putSkillNames(jsonWithTypeDescription);
			CcpJsonRepresentation jsonWithEscapedDescription = VisEmailHtml.putEscapedDescription(jsonWithSkillNames);
			CcpJsonRepresentation jsonWithPriority = jsonWithEscapedDescription.put(JnJsonInstantMessengerFields.priority, 4);
			return jsonWithPriority;
		}

		/**
		 * Adds {@code skillNames}: the {@code skill} array of the request, without repetitions, joined by commas.
		 * @param json the request
		 * @return the json with {@code skillNames}
		 */
		static CcpJsonRepresentation putSkillNames(CcpJsonRepresentation json) {
			List<String> skills = json.getAsStringList(VisEntitySkillFixHierarchyPending.Fields.skill);
			Stream<String> skillsStream = skills.stream();
			Stream<String> distinctSkillsStream = skillsStream.distinct();
			List<String> distinctSkills = distinctSkillsStream.collect(Collectors.toList());
			String skillNames = String.join(", ", distinctSkills);
			CcpJsonRepresentation jsonWithSkillNames = json.put(JsonFieldNames.skillNames, skillNames);
			return jsonWithSkillNames;
		}

		/**
		 * Placeholders of the e-mail template that do not exist in the request: {@code typeDescription} is the {@code type}
		 * written in the language of the message (association or dissociation, in Portuguese or English), resolved here because
		 * the template has no conditionals, in the same language that {@code JnMessageType.email} will use to pick the template
		 * (the one in the JSON, or the support language); {@code skillNames} is the {@code skill} array, without repetitions,
		 * joined by commas.
		 */
		public static enum JsonFieldNames implements CcpJsonFieldName{
			/** The {@code typeDescription} field. */
			typeDescription,
			/** The {@code skillNames} field. */
			skillNames
		}
	}
	/**
	 * Email to the user when a skill hierarchy fix request is refused because every one of its skills was already
	 * reviewed, for the same parent and type, in earlier requests. Uses the same placeholders as
	 * {@link VisNotifySupportAndUserAboutPendingSkillHierarchyRequest} ({@code typeDescription} and
	 * {@code skillNames}). Repeatable: every refused request is a new fact.
	 */
	public static class VisNotifyUserAboutAlreadyReviewedSkillHierarchy implements JnMessageTemplate, JnRepeatableMessage{
		/** The single instance: the class keeps no state. */
		public final static VisNotifyUserAboutAlreadyReviewedSkillHierarchy INSTANCE = new VisNotifyUserAboutAlreadyReviewedSkillHierarchy();

		private VisNotifyUserAboutAlreadyReviewedSkillHierarchy() {}

		/**
		 * Prepares the same values as the pending request notice.
		 * @param json the refused request
		 * @return the values of the template
		 */
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			CcpJsonRepresentation preparedJson = VisNotifySupportAndUserAboutPendingSkillHierarchyRequest.INSTANCE.execute(json);
			return preparedJson;
		}
	}
	/**
	 * Notice of a new skill suggestion waiting for review, to the candidate by email and to the support bot operator
	 * ({@code /reviewSkillSuggestion {email} {skill}}). Puts back the readable email (the pending entity's
	 * transformer left the hash in {@code email}) and adds {@code synonymNames}. Repeatable: every suggestion is a
	 * new fact, so the notice goes out even if the same candidate already suggested another skill today.
	 */
	public static class VisNotifySupportAndUserAboutPendingSkillRequest implements JnMessageTemplate, JnRepeatableMessage{
		/** The single instance: the class keeps no state. */
		public final static VisNotifySupportAndUserAboutPendingSkillRequest INSTANCE = new VisNotifySupportAndUserAboutPendingSkillRequest();

		private VisNotifySupportAndUserAboutPendingSkillRequest() {}

		/**
		 * Puts back the readable email and adds {@code synonymNames}, the candidate's justification escaped for the
		 * email ({@code escapedDescription}) and the priority of the ticket of the operator ({@code /reviewSkillSuggestion}: 4).
		 * @param json the suggestion
		 * @return the values of the template
		 */
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			CcpJsonRepresentation jsonWithOriginalEmail = json
					.renameField(JnJsonTransformersFieldsEntityDefault.JsonFieldNames.originalEmail, JnJsonCommonsFields.email);
			List<String> synonyms = json.getAsStringList(VisEntitySkillPending.Fields.synonym);
			String synonymNames = String.join(", ", synonyms);
			CcpJsonRepresentation jsonWithSynonymNames = jsonWithOriginalEmail.put(JsonFieldNames.synonymNames, synonymNames);
			CcpJsonRepresentation jsonWithEscapedDescription = VisEmailHtml.putEscapedDescription(jsonWithSynonymNames);
			CcpJsonRepresentation jsonWithPriority = jsonWithEscapedDescription.put(JnJsonInstantMessengerFields.priority, 4);
			return jsonWithPriority;
		}

		/** Placeholder of the templates that does not exist in the suggestion: the {@code synonym} array joined by commas. */
		public static enum JsonFieldNames implements CcpJsonFieldName{
			/** The {@code synonymNames} field. */
			synonymNames
		}
	}
	/**
	 * Email to the candidate when the suggested skill is approved, that is, when the suggestion goes to
	 * {@code VisEntitySkillApproved}. Repeatable: every review is a new fact.
	 */
	public static class VisNotifyUserAboutAprovedSkill implements JnMessageTemplate, JnRepeatableMessage{
		/** The single instance: the class keeps no state. */
		public final static VisNotifyUserAboutAprovedSkill INSTANCE = new VisNotifyUserAboutAprovedSkill();

		private VisNotifyUserAboutAprovedSkill() {}

		/**
		 * Prepares the review result (see {@code VisSkillSuggestionReviewMessage.prepare}).
		 * @param json the approved suggestion
		 * @return the values of the template
		 */
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			CcpJsonRepresentation preparedJson = VisSkillSuggestionReviewMessage.prepare(json);
			return preparedJson;
		}
	}
	/**
	 * Email to the candidate when the suggested skill is rejected, that is, when the suggestion goes to
	 * {@code VisEntitySkillRejected}. Repeatable: every review is a new fact.
	 */
	public static class VisNotifyUserAboutRejectedSkill implements JnMessageTemplate, JnRepeatableMessage{
		/** The single instance: the class keeps no state. */
		public final static VisNotifyUserAboutRejectedSkill INSTANCE = new VisNotifyUserAboutRejectedSkill();

		private VisNotifyUserAboutRejectedSkill() {}

		/**
		 * Prepares the review result (see {@code VisSkillSuggestionReviewMessage.prepare}).
		 * @param json the rejected suggestion
		 * @return the values of the template
		 */
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			CcpJsonRepresentation preparedJson = VisSkillSuggestionReviewMessage.prepare(json);
			return preparedJson;
		}
	}

	/**
	 * Tells the owner of the resume that it was saved, with the preview of how the recruiter will see it (the table of the
	 * invitation to the legacy candidates). Repeatable: every save is a new fact.
	 */
	public static class VisNotifyUserAboutSavedResume implements JnMessageTemplate, JnRepeatableMessage{
		/** The single instance: the class keeps no state. */
		public final static VisNotifyUserAboutSavedResume INSTANCE = new VisNotifyUserAboutSavedResume();

		private VisNotifyUserAboutSavedResume() {}

		/**
		 * Puts the table of the resume in {@code resumesTable} and the original e-mail of the owner in {@code email}
		 * ({@link VisBusinessPutResumePreviewInTheEmail}).
		 * @param json the saved resume
		 * @return the values of the template
		 */
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			CcpBusiness preview = new VisBusinessPutResumePreviewInTheEmail(VisNotifyUserAboutSavedResume.class);
			CcpJsonRepresentation jsonWithPreview = preview.execute(json);
			return jsonWithPreview;
		}
	}

	/**
	 * Tells the owner of the resume that it was deactivated (moved to the inactive resumes) and no longer shows up to
	 * the recruiters, with the same preview of the e-mails of the saved and of the reactivated resume: how the recruiters
	 * saw it until now. Repeatable.
	 */
	public static class VisNotifyUserAboutDeactivatedResume implements JnMessageTemplate, JnRepeatableMessage{
		/** The single instance: the class keeps no state. */
		public final static VisNotifyUserAboutDeactivatedResume INSTANCE = new VisNotifyUserAboutDeactivatedResume();

		private VisNotifyUserAboutDeactivatedResume() {}

		/**
		 * Reads the deactivated resume by id (the delete on the main entity hands over only its key, and the record is now
		 * in the twin) and puts its table in {@code resumesTable} and the original e-mail of the owner in {@code email}
		 * ({@link VisBusinessPutResumePreviewInTheEmail}).
		 * @param json the key of the resume, with {@code originalEmail}
		 * @return the values of the template
		 */
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			String originalEmail = json.getAsString(JnJsonTransformersFieldsEntityDefault.JsonFieldNames.originalEmail);
			CcpJsonRepresentation resumeKey = CcpOtherConstants.EMPTY_JSON.put(JnJsonCommonsFields.email, originalEmail);
			CcpEntity inactiveResume = VisEntityResume.ENTITY.getTwinEntity();
			CcpJsonRepresentation resume = inactiveResume.getOneById(resumeKey);
			// what came with the key (the language of the e-mail, among others) stays: the resume only adds its fields
			CcpJsonRepresentation jsonWithResume = json.mergeWithAnotherJson(resume);
			CcpJsonRepresentation resumeWithOriginalEmail = jsonWithResume
					.put(JnJsonTransformersFieldsEntityDefault.JsonFieldNames.originalEmail, originalEmail);
			CcpBusiness preview = new VisBusinessPutResumePreviewInTheEmail(VisNotifyUserAboutDeactivatedResume.class);
			CcpJsonRepresentation jsonWithPreview = preview.execute(resumeWithOriginalEmail);
			return jsonWithPreview;
		}
	}

	/**
	 * Tells the owner of the resume that it was reactivated (moved back from the inactive resumes), with the same preview
	 * of the e-mail of the saved resume: how the recruiter will see it. Repeatable.
	 */
	public static class VisNotifyUserAboutReactivatedResume implements JnMessageTemplate, JnRepeatableMessage{
		/** The single instance: the class keeps no state. */
		public final static VisNotifyUserAboutReactivatedResume INSTANCE = new VisNotifyUserAboutReactivatedResume();

		private VisNotifyUserAboutReactivatedResume() {}

		/**
		 * Reads the reactivated resume by id (the delete on the twin hands over only its key, and the record is back in
		 * the main entity) and puts its table in {@code resumesTable} and the original e-mail of the owner in
		 * {@code email} ({@link VisBusinessPutResumePreviewInTheEmail}).
		 * @param json the key of the resume, with {@code originalEmail}
		 * @return the values of the template
		 */
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			String originalEmail = json.getAsString(JnJsonTransformersFieldsEntityDefault.JsonFieldNames.originalEmail);
			CcpJsonRepresentation resumeKey = CcpOtherConstants.EMPTY_JSON.put(JnJsonCommonsFields.email, originalEmail);
			CcpJsonRepresentation resume = VisEntityResume.ENTITY.getOneById(resumeKey);
			// what came with the key (the language of the e-mail, among others) stays: the resume only adds its fields
			CcpJsonRepresentation jsonWithResume = json.mergeWithAnotherJson(resume);
			CcpJsonRepresentation resumeWithOriginalEmail = jsonWithResume
					.put(JnJsonTransformersFieldsEntityDefault.JsonFieldNames.originalEmail, originalEmail);
			CcpBusiness preview = new VisBusinessPutResumePreviewInTheEmail(VisNotifyUserAboutReactivatedResume.class);
			CcpJsonRepresentation jsonWithPreview = preview.execute(resumeWithOriginalEmail);
			return jsonWithPreview;
		}
	}

	/**
	 * Tells the support bot operator that a LinkedIn address already in the resume of another e-mail was saved in the
	 * resume of {@code email}: the resume is saved anyway, the operator checks whether the profile belongs to someone
	 * else. Repeatable: each save that takes the address from another e-mail is a new fact. Without it, two resumes
	 * saving the same address at the same time raced between the "already sent" check and the record of the sending,
	 * and the bulk of that record ended in {@code JnErrorReprocessInfiniteLoopPrevented}.
	 */
	public static class VisNotifySupportAboutSharedLinkedin implements JnMessageTemplate, JnRepeatableMessage{
		/** The single instance: the class keeps no state. */
		public final static VisNotifySupportAboutSharedLinkedin INSTANCE = new VisNotifySupportAboutSharedLinkedin();

		private VisNotifySupportAboutSharedLinkedin() {}

		/**
		 * Puts the original e-mail of the last resume that saved the address in {@code email}.
		 * @param json the address and the e-mail of the resume
		 * @return the values of the template
		 */
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			CcpJsonRepresentation jsonWithOriginalEmail = json
					.renameField(JnJsonTransformersFieldsEntityDefault.JsonFieldNames.originalEmail, JnJsonCommonsFields.email);
			return jsonWithOriginalEmail;
		}
	}

	/**
	 * Tells the owner of the resume that every data of it was deleted for good. Repeatable.
	 */
	public static class VisNotifyUserAboutDeletedResume implements JnMessageTemplate, JnRepeatableMessage{
		/** The single instance: the class keeps no state. */
		public final static VisNotifyUserAboutDeletedResume INSTANCE = new VisNotifyUserAboutDeletedResume();

		private VisNotifyUserAboutDeletedResume() {}

		/**
		 * Puts the original e-mail of the owner in {@code email}.
		 * @param json the key of the resume
		 * @return the values of the template
		 */
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			CcpJsonRepresentation jsonWithOriginalEmail = json
					.renameField(JnJsonTransformersFieldsEntityDefault.JsonFieldNames.originalEmail, JnJsonCommonsFields.email);
			return jsonWithOriginalEmail;
		}
	}

	/**
	 * Sends a recruiter the table of the resumes added or changed in the last days. Repeatable since 2026-11-16 (asked by
	 * the user for the daily process, the only one that sends this e-mail besides the support): the "already sent" rule
	 * of {@code jn_email_message_sent} (one e-mail of the kind per recipient and day) no longer stops it, so a second run
	 * of the process on the same day sends again. The other rules (suppressed address, parameters, template) still apply.
	 */
	public static class VisNotifyRecruiterAboutResumes implements JnMessageTemplate, JnRepeatableMessage{
		/** The single instance: the class keeps no state. */
		public final static VisNotifyRecruiterAboutResumes INSTANCE = new VisNotifyRecruiterAboutResumes();

		private VisNotifyRecruiterAboutResumes() {}

		/**
		 * The values of the template are already in the json (the readable e-mail of the recruiter, the table, the links).
		 * @param json the values of the e-mail
		 * @return the same json
		 */
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			return json;
		}
	}

	/**
	 * Sends a recruiter whose e-mail is in the text of a job posting ({@code /saveJobPosting} or a group of the support bot,
	 * since 2026-11-27) the resumes found for it: the text of the job posting opens the e-mail, without the paragraph "see
	 * all", and the subject is the first line of the text. Repeatable as {@link VisNotifyRecruiterAboutResumes}: what keeps
	 * it once a day is the list of the recruiter in {@code vis_recruiter_resumes}.
	 */
	public static class VisNotifyRecruiterAboutResumesOfTheJobPosting implements JnMessageTemplate, JnRepeatableMessage{
		/** The single instance: the class keeps no state. */
		public final static VisNotifyRecruiterAboutResumesOfTheJobPosting INSTANCE = new VisNotifyRecruiterAboutResumesOfTheJobPosting();

		private VisNotifyRecruiterAboutResumesOfTheJobPosting() {}

		/**
		 * The values of the template are already in the json (the subject, the text of the job posting, the table, the links).
		 * @param json the values of the e-mail
		 * @return the same json
		 */
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			return json;
		}
	}

	/**
	 * Sends the recruiter of a position that receives its resumes instantly the resume just saved that matches it ("Cv
	 * recebido para a vaga", since 2026-11-24). Repeatable: one position receives several resumes a day, and what keeps
	 * each pair once is {@code vis_position_resume_sent}.
	 */
	public static class VisNotifyRecruiterAboutResumeOfThePosition implements JnMessageTemplate, JnRepeatableMessage{
		/** The single instance: the class keeps no state. */
		public final static VisNotifyRecruiterAboutResumeOfThePosition INSTANCE = new VisNotifyRecruiterAboutResumeOfThePosition();

		private VisNotifyRecruiterAboutResumeOfThePosition() {}

		/**
		 * The values of the template are already in the json.
		 * @param json the values of the e-mail
		 * @return the same json
		 */
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			return json;
		}
	}

	/**
	 * Sends the recruiter of a position that receives its resumes hourly, daily or weekly the resumes that match it saved in
	 * the period, in the order of the position ("{n} Cvs recebidos para a vaga", since 2026-11-24). Repeatable: a recruiter
	 * with several positions, or a position of the hourly frequency, receives several e-mails a day.
	 */
	public static class VisNotifyRecruiterAboutResumesOfThePosition implements JnMessageTemplate, JnRepeatableMessage{
		/** The single instance: the class keeps no state. */
		public final static VisNotifyRecruiterAboutResumesOfThePosition INSTANCE = new VisNotifyRecruiterAboutResumesOfThePosition();

		private VisNotifyRecruiterAboutResumesOfThePosition() {}

		/**
		 * The values of the template are already in the json.
		 * @param json the values of the e-mail
		 * @return the same json
		 */
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			return json;
		}
	}
	/**
	 * Invites a candidate of the legacy index to register the resume in the new form, with a preview of how the recruiters
	 * will see it. Sent once to each candidate, by a process that runs only at the deploy. Repeatable for the "already sent"
	 * rule, which lasts a day: what keeps it once is the record of that process, and a simulation must not refuse the sending.
	 */
	public static class VisInviteLegacyCandidate implements JnMessageTemplate, JnRepeatableMessage{
		/** The single instance: the class keeps no state. */
		public final static VisInviteLegacyCandidate INSTANCE = new VisInviteLegacyCandidate();

		private VisInviteLegacyCandidate() {}

		/**
		 * The values of the template are already in the json (the e-mail of the candidate, the table, the link of the form).
		 * @param json the values of the e-mail
		 * @return the same json
		 */
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			return json;
		}
	}

	/**
	 * The monthly e-mail of the job postings to the candidates (since 2026-12-11): the job postings of the last 7 days the
	 * tab {@code posts} shows to the owner of a resume of the platform, or that the old registration of a candidate of the
	 * legacy index without a resume would find, the first 10 of them, sent on the 1st of each month to whoever has at
	 * least 2. Repeatable for the "already sent" rule, which lasts a day: what keeps it once a month is the control file of
	 * the process, and a preview must not refuse the sending.
	 */
	public static class VisNotifyCandidateAboutJobPostingsOfTheWeek implements JnMessageTemplate, JnRepeatableMessage{
		/** The single instance: the class keeps no state. */
		public final static VisNotifyCandidateAboutJobPostingsOfTheWeek INSTANCE = new VisNotifyCandidateAboutJobPostingsOfTheWeek();

		private VisNotifyCandidateAboutJobPostingsOfTheWeek() {}

		/**
		 * The values of the template are already in the json (the total, the cards, the link "see all", the front).
		 * @param json the values of the e-mail
		 * @return the same json
		 */
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			return json;
		}
	}

	/**
	 * Tells the owner of a resume, through the user bot, that the support confirmed as invalid the LinkedIn address
	 * reported by a recruiter (since 2026-11-12): the records of {@code vis_resume_message} of the kind
	 * {@code invalidLinkedinAddress}.
	 */
	public static class VisInvalidLinkedinAddress extends VisMessageToTheResumeOwner{
		/** The single instance: the class keeps no state. */
		public final static VisInvalidLinkedinAddress INSTANCE = new VisInvalidLinkedinAddress();

		private VisInvalidLinkedinAddress() {
			super(VisResumeMessageTypes.invalidLinkedinAddress);
		}
	}

	/**
	 * Tells the owner of a resume, through the user bot, that a recruiter viewed it (since 2026-11-12): the records of
	 * {@code vis_resume_message} of the kind {@code newViewInYourResume}, saved by every save of the view
	 * ({@code VisBusinessTellTheOwnerAboutTheView}).
	 */
	public static class VisNewViewInYourResume extends VisMessageToTheResumeOwner{
		/** The single instance: the class keeps no state. */
		public final static VisNewViewInYourResume INSTANCE = new VisNewViewInYourResume();

		private VisNewViewInYourResume() {
			super(VisResumeMessageTypes.newViewInYourResume);
		}
	}

	/**
	 * Tells the owner of a resume, through the user bot, about a job posting of {@code vis_job_posting} that found the
	 * resume (since 2026-12-03): the whole text of the job posting and the moment it was posted.
	 */
	public static class VisNewJobPostingForYourResume extends VisMessageToTheResumeOwner{
		/** The single instance: the class keeps no state. */
		public final static VisNewJobPostingForYourResume INSTANCE = new VisNewJobPostingForYourResume();

		private VisNewJobPostingForYourResume() {
			super(VisResumeMessageTypes.newJobPostingForYourResume);
		}
	}

	/**
	 * Tells the owner of a resume, through the user bot, that the resume went in an e-mail of resumes to a recruiter
	 * (since 2026-12-03): the domain of the recruiter, or that the recruiter is a freelancer.
	 */
	public static class VisYourResumeWasSentToARecruiter extends VisMessageToTheResumeOwner{
		/** The single instance: the class keeps no state. */
		public final static VisYourResumeWasSentToARecruiter INSTANCE = new VisYourResumeWasSentToARecruiter();

		private VisYourResumeWasSentToARecruiter() {
			super(VisResumeMessageTypes.resumeSentToRecruiter);
		}
	}

	/**
	 * The ticket of a LinkedIn address reported by a recruiter as not opening, sent to the support operator as the command
	 * {@code /verifyLinkedinAddress <linkedinAddress> <resumeEmailSha1> <recruiterEmail>} (since 2026-11-12) by the insert
	 * of {@code vis_invalid_linkedin_report} (since 2026-11-13), with the priority {@value #PRIORITY} (since 2026-11-13; it
	 * was 4). Not repeatable: the same recruiter reporting the same resume again on the same day does not open a second ticket.
	 */
	public static class VisNotifySupportAboutInvalidLinkedinTicket implements JnMessageTemplate{
		/** The single instance: the class keeps no state. */
		public final static VisNotifySupportAboutInvalidLinkedinTicket INSTANCE = new VisNotifySupportAboutInvalidLinkedinTicket();

		/** The priority of the ticket in {@code /pendingTickets}. */
		public static final int PRIORITY = 2;

		private VisNotifySupportAboutInvalidLinkedinTicket() {}

		/**
		 * Puts the e-mail of the recruiter as typed (the stored one is the hash) and the priority of the ticket.
		 * @param json the report as saved: the address, the id of the resume and the e-mail of the recruiter
		 * @return the values of the command
		 */
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			String recruiterEmail = json.getAsString(JnJsonTransformersFieldsEntityDefault.JsonFieldNames.originalEmail);
			CcpJsonRepresentation jsonWithRecruiterEmail = json.put(VisSupportVerifyLinkedinFields.recruiterEmail, recruiterEmail);
			CcpJsonRepresentation jsonWithPriority = jsonWithRecruiterEmail.put(JnJsonInstantMessengerFields.priority, PRIORITY);
			return jsonWithPriority;
		}
	}

	/**
	 * Tells a recruiter who reported a LinkedIn address as not opening that the support found that the profile exists:
	 * maybe only they cannot see it (since 2026-11-12). Repeatable.
	 */
	public static class VisNotifyRecruiterAboutUnreachableLinkedin implements JnMessageTemplate, JnRepeatableMessage{
		/** The single instance: the class keeps no state. */
		public final static VisNotifyRecruiterAboutUnreachableLinkedin INSTANCE = new VisNotifyRecruiterAboutUnreachableLinkedin();

		private VisNotifyRecruiterAboutUnreachableLinkedin() {}

		/**
		 * The values of the template are already in the json (the e-mail of the recruiter and the address).
		 * @param json the values of the e-mail
		 * @return the same json
		 */
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			return json;
		}
	}
}
