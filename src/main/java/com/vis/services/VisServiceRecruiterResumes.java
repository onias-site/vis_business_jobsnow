package com.vis.services;

import java.util.List;

import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityDecoratorTypes;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityFactory;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpEmailDecorator;
import com.ccp.decorators.CcpHashDecorator;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.decorators.CcpStringDecorator;
import com.ccp.hash.CcpHashAlgorithm;
import com.vis.business.compatibility.VisResumeRecruiterCompatibility;
import com.ccp.dependency.injection.CcpDependencyInjection;
import com.ccp.especifications.db.crud.CcpCrud;
import com.ccp.especifications.db.bulk.CcpErrorBulkEntityRecordNotFound;
import com.ccp.flow.CcpErrorFlowDisturb;
import com.ccp.process.CcpProcessStatusDefault;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.jn.services.JnService;
import com.jn.utils.JnLanguage;
import com.vis.business.recruiter.resumes.VisBusinessDefaultResumeAlias;
import com.vis.business.recruiter.resumes.VisBusinessEditViewedResume;
import com.vis.business.recruiter.resumes.VisBusinessMoveViewedResume;
import com.vis.business.recruiter.resumes.VisViewedResumeMoves;
import com.vis.business.recruiter.resumes.VisBusinessLoadSkillRankings;
import com.vis.business.recruiter.resumes.VisRecruiterLinks;
import com.vis.business.recruiter.resumes.VisBusinessResumesOfThePositionFilters;
import com.vis.business.recruiter.resumes.VisBusinessViewedResumeDetails;
import com.vis.business.recruiter.resumes.VisBusinessViewedResumesOfTheMonth;
import com.vis.business.recruiter.resumes.VisRecruiterResumesFields;
import com.vis.business.recruiter.resumes.VisBusinessSendResumesToRecruiters;
import com.vis.entities.VisEntityInvalidLinkedinReport;
import com.vis.entities.VisEntityRecruiter;
import com.vis.entities.VisEntityPositionResumes;
import com.vis.entities.VisEntityRecruiterResumes;
import com.vis.entities.VisEntityRecruiterUnsubscribed;
import com.vis.entities.VisEntityResume;
import com.vis.entities.VisEntityResumeRestriction;
import com.vis.entities.VisEntityViewedResume;
import com.vis.status.VisProcessStatusInvalidLinkedin;
import com.vis.status.VisProcessStatusViewedResume;
import com.vis.business.bots.linkedin.VisSupportVerifyLinkedinInactivateTheView;
import com.ccp.especifications.db.crud.CcpGetEntityId;
import com.jn.utils.JnDeleteKeysFromCache;

/**
 * The actions of the recruiter that come from the e-mail of resumes: open a resume (and save the view), give it an
 * alias, stop receiving the e-mail (the three by a link signed for the recruiter, without a login) and see every resume
 * of the last e-mail (logged in). All of them read by id (OQL).
 */
public enum VisServiceRecruiterResumes implements JnService {
	/**
	 * Opens a resume of the e-mail: saves the view of the recruiter (with the alias they already gave to the resume, or
	 * the suggested one) and answers the LinkedIn of the resume, the alias and whether the view is inactive. A view in
	 * the twin ({@code vis_inactive_viewed_resume}, where the report of the LinkedIn puts it) is not saved again: the
	 * resume opens with the alias kept there, and the page does not let the view be saved (since 2026-11-13). Since
	 * 2026-11-15 it also answers, in {@code preview}, the fields of the preview of the resume (the same of the details of
	 * the views of the month), shown by the front end in a modal before the form that saves the view. Since 2026-12-02 a
	 * recruiter who opens their own resume (the e-mail of the recruiter is the e-mail of the resume) saves no view.
	 */
	ViewResumeFromEmail{
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			CcpJsonRepresentation resume = getResumeOfTheLink(json);
			String email = json.getAsString(JnJsonCommonsFields.email);
			String linkedinAddress = resume.getAsString(VisEntityResume.Fields.linkedinAddress);
			CcpJsonRepresentation view = CcpOtherConstants.EMPTY_JSON
					.put(VisEntityViewedResume.Fields.linkedin, linkedinAddress)
					.put(VisEntityViewedResume.Fields.email, email);
			CcpJsonRepresentation storedViews = this.loadTheViews(view);
			CcpEntity twinEntity = VisEntityViewedResume.ENTITY.getTwinEntity();
			boolean inactiveView = storedViews.containsField(twinEntity);
			CcpJsonRepresentation preview = VisBusinessViewedResumeDetails.getPreview(resume);
			CcpJsonRepresentation response = CcpOtherConstants.EMPTY_JSON
					.put(VisRecruiterResumesFields.preview, preview)
					.put(VisEntityResume.Fields.linkedinAddress, linkedinAddress)
					.put(VisRecruiterResumesFields.inactiveView, inactiveView);
			if(inactiveView) {
				CcpJsonRepresentation inactiveStoredView = storedViews.getInnerJson(twinEntity);
				String inactiveAlias = inactiveStoredView.getAsString(VisEntityViewedResume.Fields.alias);
				return response.put(VisEntityViewedResume.Fields.alias, inactiveAlias);
			}
			String alias = getAlias(storedViews, resume);
			CcpJsonRepresentation responseWithAlias = response.put(VisEntityViewedResume.Fields.alias, alias);
			// the recruiter opening their own resume is not a view (since 2026-12-02)
			boolean ownResume = isTheResumeOfTheRecruiter(email, resume);
			if(ownResume) {
				return responseWithAlias;
			}
			CcpJsonRepresentation viewWithAlias = view.put(VisEntityViewedResume.Fields.alias, alias);
			CcpJsonRepresentation viewWithTheResume = putTheViewedResume(viewWithAlias, resume);
			VisEntityViewedResume.ENTITY.save(viewWithTheResume);
			return responseWithAlias;
		}

		/**
		 * The view of the recruiter on both sides, in one read: under the name of each entity where it is.
		 * @param view the key of the view, as typed
		 * @return the stored views, by entity
		 */
		private CcpJsonRepresentation loadTheViews(CcpJsonRepresentation view) {
			CcpEntity twinEntity = VisEntityViewedResume.ENTITY.getTwinEntity();
			CcpJsonRepresentation resultingData = new CcpGetEntityId(view)
			.toBeginProcedureAnd()
				.loadThisIdFromEntity(VisEntityViewedResume.ENTITY).and()
				.loadThisIdFromEntity(twinEntity)
				.andFinally(CcpEntity.JsonFieldNames._entities)
			.endThisProcedureRetrievingTheResultingData(this, CcpOtherConstants.DO_NOTHING, CcpOtherConstants.DO_NOTHING, JnDeleteKeysFromCache.INSTANCE)
			;
			boolean noView = false == resultingData.containsField(CcpEntity.JsonFieldNames._entities);
			if(noView) {
				return CcpOtherConstants.EMPTY_JSON;
			}
			CcpJsonRepresentation storedViews = resultingData.getInnerJson(CcpEntity.JsonFieldNames._entities);
			return storedViews;
		}

		/** The alias the recruiter already gave to the resume, or the suggested one when they never viewed it. */
		private String getAlias(CcpJsonRepresentation storedViews, CcpJsonRepresentation resume) {
			boolean viewed = storedViews.containsField(VisEntityViewedResume.ENTITY);
			if(viewed) {
				CcpJsonRepresentation savedView = storedViews.getInnerJson(VisEntityViewedResume.ENTITY);
				String savedAlias = savedView.getAsString(VisEntityViewedResume.Fields.alias);
				return savedAlias;
			}
			List<CcpJsonRepresentation> resumes = List.of(resume);
			CcpJsonRepresentation resumesJson = CcpOtherConstants.EMPTY_JSON.put(VisRecruiterResumesFields.resumes, resumes);
			CcpJsonRepresentation withRankings = VisBusinessLoadSkillRankings.INSTANCE.execute(resumesJson);
			CcpJsonRepresentation rankings = withRankings.getInnerJson(VisRecruiterResumesFields.rankings);
			CcpJsonRepresentation aliasInput = resume
					.put(VisRecruiterResumesFields.rankings, rankings)
					.put(JnJsonCommonsFields.language, JnLanguage.portuguese);
			CcpJsonRepresentation withDefaultAlias = VisBusinessDefaultResumeAlias.INSTANCE.execute(aliasInput);
			String defaultAlias = withDefaultAlias.getAsString(VisRecruiterResumesFields.defaultAlias);
			return defaultAlias;
		}
	},
	/**
	 * Saves the alias the recruiter gave to a resume of the e-mail ("save view"). A view in the twin
	 * ({@code vis_inactive_viewed_resume}) is not saved: the save would take it out of there (since 2026-11-13).
	 */
	SaveResumeAliasFromEmail{
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			CcpJsonRepresentation resume = getResumeOfTheLink(json);
			String email = json.getAsString(JnJsonCommonsFields.email);
			String alias = json.getAsString(VisEntityViewedResume.Fields.alias);
			CcpJsonRepresentation response = CcpOtherConstants.EMPTY_JSON.put(VisEntityViewedResume.Fields.alias, alias);
			// the recruiter giving an alias to their own resume saves no view (since 2026-12-02)
			boolean ownResume = isTheResumeOfTheRecruiter(email, resume);
			if(ownResume) {
				return response;
			}
			String linkedinAddress = resume.getAsString(VisEntityResume.Fields.linkedinAddress);
			CcpJsonRepresentation view = CcpOtherConstants.EMPTY_JSON
					.put(VisEntityViewedResume.Fields.linkedin, linkedinAddress)
					.put(VisEntityViewedResume.Fields.email, email);
			CcpEntity twinEntity = VisEntityViewedResume.ENTITY.getTwinEntity();
			boolean inactiveView = twinEntity.exists(view);
			if(inactiveView) {
				return VisProcessStatusViewedResume.inactiveView.throwException(json);
			}
			CcpJsonRepresentation viewWithAlias = view.put(VisEntityViewedResume.Fields.alias, alias);
			CcpJsonRepresentation viewWithTheResume = putTheViewedResume(viewWithAlias, resume);
			VisEntityViewedResume.ENTITY.save(viewWithTheResume);
			return response;
		}
	},
	/**
	 * Reports that the LinkedIn address of a resume of the e-mail does not open (since 2026-11-12): saves the report in
	 * {@code vis_invalid_linkedin_report} (since 2026-11-13, a ticket of the recruiter in the screen of tickets), whose
	 * insert opens the ticket {@code /verifyLinkedinAddress <linkedinAddress> <resumeEmailSha1> <recruiterEmail>} in
	 * {@code /pendingTickets} of the support operator, who tells whether the recruiter is right. The view of the
	 * recruiter goes to the twin at once. The link must be valid, as to open the resume.
	 */
	ReportInvalidLinkedinFromEmail{
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			CcpJsonRepresentation resume = getResumeOfTheLink(json);
			String email = json.getAsString(JnJsonCommonsFields.email);
			String resumeId = json.getAsString(VisRecruiterResumesFields.resumeId);
			String linkedinAddress = resume.getAsString(VisEntityResume.Fields.linkedinAddress);
			CcpJsonRepresentation report = CcpOtherConstants.EMPTY_JSON
					.put(VisEntityInvalidLinkedinReport.Fields.email, email)
					.put(VisEntityInvalidLinkedinReport.Fields.linkedinAddress, linkedinAddress)
					.put(VisEntityInvalidLinkedinReport.Fields.resumeEmailSha1, resumeId);
			// the insert sends the ticket to the operator; a report still waiting for the support changes nothing
			VisEntityInvalidLinkedinReport.ENTITY.save(report);
			// the view goes to the twin at once, with its comment (since 2026-11-13): the resume no longer goes to this
			// recruiter, whatever the support decides
			CcpJsonRepresentation view = CcpOtherConstants.EMPTY_JSON
					.put(VisEntityViewedResume.Fields.linkedin, linkedinAddress)
					.put(VisEntityViewedResume.Fields.email, email);
			VisSupportVerifyLinkedinInactivateTheView.INSTANCE.execute(view);
			CcpJsonRepresentation response = CcpOtherConstants.EMPTY_JSON.put(VisEntityResume.Fields.linkedinAddress, linkedinAddress);
			return response;
		}
	},
	/**
	 * Stops the e-mails of resumes to the recruiter: records the unsubscription ({@code vis_recruiter_unsubscribed}) and
	 * moves them to the inactive recruiters ({@code vis_inactive_recruiter}).
	 */
	UnsubscribeFromResumesEmail{
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			String email = json.getAsString(JnJsonCommonsFields.email);
			String token = json.getAsString(VisRecruiterResumesFields.token);
			boolean invalidLink = false == VisRecruiterLinks.unsubscribe.matches(token, email);
			if(invalidLink) {
				throw new CcpErrorFlowDisturb(json, CcpProcessStatusDefault.UNHAUTHORIZED);
			}
			CcpJsonRepresentation recruiter = CcpOtherConstants.EMPTY_JSON.put(VisEntityRecruiter.Fields.email, email);
			// the unsubscription of their own will is kept apart from the inactivations by the daily process
			CcpJsonRepresentation unsubscribed = CcpOtherConstants.EMPTY_JSON.put(VisEntityRecruiterUnsubscribed.Fields.email, email);
			VisEntityRecruiterUnsubscribed.ENTITY.save(unsubscribed);
			boolean active = VisEntityRecruiter.ENTITY.exists(recruiter);
			// a second click on the link finds the recruiter already inactive: the answer is the same
			if(active) {
				VisEntityRecruiter.ENTITY.delete(recruiter);
			}
			return recruiter;
		}
	},
	/** Every resume of the last e-mail of the recruiter logged in (the screen "see all"). */
	GetResumesOfTheWeek{
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			String email = json.getAsString(JnJsonCommonsFields.email);
			CcpJsonRepresentation recruiter = CcpOtherConstants.EMPTY_JSON.put(VisEntityRecruiterResumes.Fields.email, email);
			CcpJsonRepresentation recruiterResumes = VisEntityRecruiterResumes.ENTITY.getOneById(recruiter);
			List<CcpJsonRepresentation> resumes = recruiterResumes.getAsJsonList(VisEntityRecruiterResumes.Fields.resumes);
			CcpJsonRepresentation response = CcpOtherConstants.EMPTY_JSON.put(VisEntityRecruiterResumes.Fields.resumes, resumes);
			return response;
		}
	},
	/**
	 * Every resume of the last e-mail of a position (link "see all" of the e-mails "{n} Cvs recebidos para a vaga", since
	 * 2026-11-24): the list written before the e-mail went out, read by id (the e-mail that receives the resumes of the
	 * position and its title).
	 */
	GetResumesOfThePosition{
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			String email = json.getAsString(JnJsonCommonsFields.email);
			String title = json.getAsString(VisEntityPositionResumes.Fields.title);
			String yearMonth = json.getAsString(VisEntityPositionResumes.Fields.yearMonth);
			CcpJsonRepresentation positionKey = CcpOtherConstants.EMPTY_JSON
					.put(VisEntityPositionResumes.Fields.email, email)
					.put(VisEntityPositionResumes.Fields.title, title)
					.put(VisEntityPositionResumes.Fields.yearMonth, yearMonth);
			CcpJsonRepresentation positionResumes = VisEntityPositionResumes.ENTITY.getOneById(positionKey);
			List<CcpJsonRepresentation> resumes = positionResumes.getAsJsonList(VisEntityPositionResumes.Fields.resumes);
			CcpJsonRepresentation response = CcpOtherConstants.EMPTY_JSON.put(VisEntityPositionResumes.Fields.resumes, resumes);
			return response;
		}
	},
	/**
	 * The resumes that satisfy the filters of a position, listed to the recruiter logged in (link "Ver quais são estes
	 * currículos" of the position form, since 2026-11-22): the resumes of the ids the count returned, read by id, as the
	 * rows of the screen of the resumes of the week, the unwanted ones apart.
	 */
	GetResumesOfThePositionFilters{
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			CcpJsonRepresentation response = VisBusinessResumesOfThePositionFilters.INSTANCE.execute(json);
			return response;
		}
	},
	/** The resumes the recruiter logged in viewed in a month (the views kept by every save of {@code vis_viewed_resume}). */
	GetViewedResumesOfTheMonth{
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			CcpJsonRepresentation response = VisBusinessViewedResumesOfTheMonth.INSTANCE.execute(json);
			return response;
		}
	},
	/** The details of a resume the recruiter logged in viewed in a month, as a row of the e-mail of resumes. */
	GetViewedResumeDetails{
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			CcpJsonRepresentation response = VisBusinessViewedResumeDetails.INSTANCE.execute(json);
			return response;
		}
	},
	/**
	 * "Editar detalhes" of the screen of the viewed resumes (since 2026-11-15): the alias and the comment of a view of the
	 * recruiter logged in, saved on the side where the view is (a view of the twin stays there).
	 */
	EditViewedResume{
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			CcpJsonRepresentation response = VisBusinessEditViewedResume.INSTANCE.execute(json);
			return response;
		}
	},
	/**
	 * "Negativar CV" of the screen of the viewed resumes (since 2026-11-15): the view of the recruiter logged in goes to
	 * the twin, and the resume no longer goes to them in the e-mail of resumes.
	 */
	MarkViewedResumeAsUnwanted{
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			VisBusinessMoveViewedResume moveToTheTwin = new VisBusinessMoveViewedResume(VisViewedResumeMoves.unwanted);
			CcpJsonRepresentation response = moveToTheTwin.execute(json);
			return response;
		}
	},
	/**
	 * "Positivar CV" of the screen of the viewed resumes (since 2026-11-15): the view of the recruiter logged in comes
	 * back from the twin, and the resume can go to them again in the e-mail of resumes.
	 */
	MarkViewedResumeAsWanted{
		public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
			VisBusinessMoveViewedResume bringBackFromTheTwin = new VisBusinessMoveViewedResume(VisViewedResumeMoves.wanted);
			CcpJsonRepresentation response = bringBackFromTheTwin.execute(json);
			return response;
		}
	},
	;

	/**
	 * Tells whether the recruiter is the candidate of the resume: the resume keeps the e-mail of the candidate as its
	 * SHA-1 (LGPD), so the e-mail of the recruiter is compared by the same hash.
	 * @param recruiterEmail the e-mail of the recruiter, as typed
	 * @param resume the resume, as stored
	 * @return {@code true} when both are the same person
	 */
	private static boolean isTheResumeOfTheRecruiter(String recruiterEmail, CcpJsonRepresentation resume) {
		String resumeEmailHash = resume.getAsString(VisEntityResume.Fields.email);
		CcpStringDecorator recruiterEmailDecorator = new CcpStringDecorator(recruiterEmail);
		CcpEmailDecorator recruiterEmailAsEmail = recruiterEmailDecorator.email();
		CcpHashDecorator recruiterEmailHashDecorator = recruiterEmailAsEmail.hash();
		String recruiterEmailHash = recruiterEmailHashDecorator.asString(CcpHashAlgorithm.SHA1);
		boolean sameEmail = recruiterEmailHash.equals(resumeEmailHash);
		return sameEmail;
	}

	/**
	 * The view with the values of the viewed resume that the save keeps in the groups of its ddds.
	 * @param view the view to be saved
	 * @param resume the viewed resume, as stored
	 * @return the view with those values
	 */
	private static CcpJsonRepresentation putTheViewedResume(CcpJsonRepresentation view, CcpJsonRepresentation resume) {
		CcpJsonRepresentation viewWithTheResume = VisBusinessEditViewedResume.putTheViewedResume(view, resume);
		return viewWithTheResume;
	}

	/**
	 * The resume of a signed link of the e-mail, read by its id. The companies the resume forbids are checked now, not
	 * only when the e-mail went out: a candidate who forbids the company of the recruiter after the e-mail closes the
	 * link. The answer is the same of a resume no longer active, so the recruiter does not learn they were forbidden.
	 * @throws CcpErrorFlowDisturb {@code 401} when the link was not signed for this recruiter and resume; {@code 404}
	 * when the resume is no longer active, now forbids the company of the recruiter or has a restriction its owner must
	 * correct ({@code vis_resume_restriction}); {@code 410} when the support
	 * confirmed that its LinkedIn address is invalid
	 */
	private static CcpJsonRepresentation getResumeOfTheLink(CcpJsonRepresentation json) {
		String email = json.getAsString(JnJsonCommonsFields.email);
		String resumeId = json.getAsString(VisRecruiterResumesFields.resumeId);
		String token = json.getAsString(VisRecruiterResumesFields.token);
		boolean invalidLink = false == VisRecruiterLinks.view.matches(token, email, resumeId);
		if(invalidLink) {
			throw new CcpErrorFlowDisturb(json, CcpProcessStatusDefault.UNHAUTHORIZED);
		}
		CcpJsonRepresentation resume = getActiveResume(json, resumeId);
		// the support confirmed that the LinkedIn address does not open (since 2026-11-12): no view is saved or counted
		CcpJsonRepresentation resumeOfTheRules = VisResumeRecruiterCompatibility.getResume(resume);
		boolean invalidLinkedinAddress = resumeOfTheRules.getAsBoolean(VisEntityResume.Fields.invalidLinkedinAddress);
		if(invalidLinkedinAddress) {
			return VisProcessStatusInvalidLinkedin.invalidLinkedinAddress.throwException(json);
		}
		// every other rule of the screens between recruiter and resume (VisResumeRecruiterCompatibility: a restriction to
		// correct, the company of the recruiter forbidden): the same answer of a resume no longer active
		List<CcpJsonRepresentation> resumes = List.of(resume);
		List<CcpJsonRepresentation> resumesToShow = VisResumeRecruiterCompatibility.getResumesTheRecruiterMayBeShown(email, resumes);
		boolean hidden = resumesToShow.isEmpty();
		if(hidden) {
			throw new CcpErrorFlowDisturb(json, CcpProcessStatusDefault.NOT_FOUND);
		}
		return resume;
	}

	/**
	 * The resume read by its id.
	 * @throws CcpErrorFlowDisturb {@code 404} when the resume is no longer active
	 */
	private static CcpJsonRepresentation getActiveResume(CcpJsonRepresentation json, String resumeId) {
		CcpCrud crud = CcpDependencyInjection.getDependency(CcpCrud.class);
		String resumeEntityName = VisEntityResume.ENTITY.getEntityMetaData().entityName;
		try {
			CcpJsonRepresentation resume = crud.getOneById(resumeEntityName, resumeId);
			return resume;
		} catch (CcpErrorBulkEntityRecordNotFound resumeNoLongerActive) {
			throw new CcpErrorFlowDisturb(json, CcpProcessStatusDefault.NOT_FOUND);
		}
	}
}
