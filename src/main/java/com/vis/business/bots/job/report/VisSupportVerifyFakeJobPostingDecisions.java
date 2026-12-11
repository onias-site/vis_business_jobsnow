package com.vis.business.bots.job.report;

import java.util.List;
import java.util.ArrayList;

import com.ccp.business.CcpBusiness;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.vis.business.job.posting.VisJobPostingLockResult;
import com.vis.business.job.posting.VisJobPostingLocks;
import com.vis.entities.VisEntityJobPosting;
import com.vis.entities.VisEntityJobPostingReport;

/**
 * The decisions of the operator about a report of a fake job posting ({@code /verifyFakeJobPostingReport}), each one with
 * the answers that choose it (without accents and in lower case), what it does, its reply and its status. Every decision
 * closes the report.
 */
public enum VisSupportVerifyFakeJobPostingDecisions {
	/**
	 * The report is right ("Confirmar"): who posted the job posting, when a user posted it, is locked for the month
	 * ({@code accepted}), and the job posting is deleted with its children in the groups of {@code jn_grouper} and its
	 * counts in the rankings of the resumes.
	 */
	accepted(VisSupportVerifyFakeJobPostingMessages.accepted, VisSupportVerifyFakeJobPostingStatus.accepted, Answers.confirmar, Answers.confirm) {
		void decide(CcpJsonRepresentation json, CcpBusiness context) {
			CcpJsonRepresentation jobPosting = VisSupportVerifyFakeJobPostingConversation.getJobPosting(json, context);
			boolean jobPostingNotFound = jobPosting.isEmpty();

			if(jobPostingNotFound) {
				return;
			}

			String posterEmail = jobPosting.getAsString(VisEntityJobPosting.Fields.posterEmail);
			String type = json.getAsString(VisEntityJobPostingReport.Fields.type);
			boolean postedByAUser = false == posterEmail.isEmpty();

			if(postedByAUser) {
				VisJobPostingLocks.lock(posterEmail, VisJobPostingLockResult.accepted, type);
			}

			VisEntityJobPosting.ENTITY.delete(jobPosting);
		}
	},
	/** The report is wrong ("Negar"): who reported is locked for the month ({@code reverted}). */
	reverted(VisSupportVerifyFakeJobPostingMessages.reverted, VisSupportVerifyFakeJobPostingStatus.reverted, Answers.negar, Answers.deny) {
		void decide(CcpJsonRepresentation json, CcpBusiness context) {
			String reporterEmail = json.getAsString(VisSupportVerifyFakeJobPostingFields.reporterEmail);
			String hashedEmail = VisJobPostingLocks.hashOf(reporterEmail);
			String type = json.getAsString(VisEntityJobPostingReport.Fields.type);
			VisJobPostingLocks.lock(hashedEmail, VisJobPostingLockResult.reverted, type);
		}
	},
	/** It cannot be told ("Inconclusiva"): nobody is locked. */
	inconclusive(VisSupportVerifyFakeJobPostingMessages.inconclusive, VisSupportVerifyFakeJobPostingStatus.inconclusive, Answers.inconclusiva, Answers.inconclusive) {
		void decide(CcpJsonRepresentation json, CcpBusiness context) {
		}
	},
	;

	/** The answers of the operator, without accents and in lower case. */
	enum Answers implements CcpJsonFieldName {
		/** The report is right, in Portuguese. */
		confirmar,
		/** The report is right, in English. */
		confirm,
		/** The report is wrong, in Portuguese. */
		negar,
		/** The report is wrong, in English. */
		deny,
		/** It cannot be told, in Portuguese. */
		inconclusiva,
		/** It cannot be told, in English. */
		inconclusive,
	}

	/** The reply to the operator. */
	final VisSupportVerifyFakeJobPostingMessages reply;

	/** The status that ends the session. */
	final VisSupportVerifyFakeJobPostingStatus status;

	/** The answers that choose the decision. */
	final List<String> answers;

	/**
	 * Keeps the reply, the status and the answers.
	 * @param reply the reply to the operator
	 * @param status the status that ends the session
	 * @param answers the answers that choose the decision
	 */
	private VisSupportVerifyFakeJobPostingDecisions(VisSupportVerifyFakeJobPostingMessages reply, VisSupportVerifyFakeJobPostingStatus status, Answers... answers) {
		this.reply = reply;
		this.status = status;
		List<String> answerTexts = new ArrayList<>();
		for (Answers answer : answers) {
			String answerText = answer.getValue();
			answerTexts.add(answerText);
		}
		this.answers = List.copyOf(answerTexts);
	}

	/**
	 * Does what the decision does, before the report is closed.
	 * @param json the session, with the parameters of the command
	 * @param context who decides
	 */
	abstract void decide(CcpJsonRepresentation json, CcpBusiness context);
}
