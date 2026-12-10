package com.vis.business.bots.recruiter;

import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpEmailDecorator;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.decorators.CcpStringDecorator;
import com.ccp.decorators.CcpTextDecorator;
import com.ccp.especifications.db.query.CcpQueryOptions;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.flow.CcpErrorFlowDisturb;
import com.ccp.json.validations.global.engine.CcpJsonValidationError;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.vis.business.recruiter.VisBusinessPrepareRecruiter;
import com.vis.entities.VisEntityRecruiter;

/**
 * {@code /deleteRecruiter <domain>} ({@code /excluirRh}) of the support bot (since 2026-12-09): the text typed is a domain,
 * not an e-mail, so the command is applied to every recruiter, active or inactive, whose {@code domain} is exactly the one
 * typed (a subdomain is another domain). Each e-mail found in {@code vis_recruiter} or in {@code vis_inactive_recruiter}
 * is recorded in {@code vis_recruiter_unsubscribed} and deleted from both sides with the history of its versions
 * ({@code deleteAnyWhere}), as the command does to a single e-mail.
 * <p>The domain is valid when an address made of it is valid and accepted by the rules of the recruiter
 * ({@link VisBusinessPrepareRecruiter}), which also give it in the form the recruiters keep it. A support bot command is
 * not an online request, so the recruiters of the domain are found by a query (OQL).
 */
class VisSupportDeleteRecruitersOfTheDomain implements CcpBusiness {
	/** The single instance: the class keeps no state. */
	static final VisSupportDeleteRecruitersOfTheDomain INSTANCE = new VisSupportDeleteRecruitersOfTheDomain();

	private VisSupportDeleteRecruitersOfTheDomain() {}

	/** How many recruiters each page of the scroll brings. */
	private static final int PAGE_SIZE = 1000;

	/** Parameters of the texts and constants of the procedure. */
	enum Fields implements CcpJsonFieldName {
		/** How many recruiters of the domain were deleted. */
		total,
		/** The local part of the address that checks the domain. */
		PROBE_ADDRESS { public String getValue() { return "recruiter@"; } },
		/** How long each page of the scroll is kept. */
		SCROLL_TIME { public String getValue() { return "1m"; } },
	}

	/**
	 * Deletes every recruiter of the domain and records each one as unsubscribed.
	 * @param json the session, with the domain in {@code email}
	 * @return the session with the reply {@code domainDeleted} or {@code domainWithoutRecruiters}
	 * @throws CcpErrorFlowDisturb with {@code invalidEmail} when the text is not a valid domain
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		String typedDomain = json.getAsString(JnJsonCommonsFields.email);
		String domain = getDomain(json, typedDomain);
		Set<String> emails = getEmailsOfTheDomain(domain);
		CcpJsonRepresentation parameters = CcpOtherConstants.EMPTY_JSON.put(VisEntityRecruiter.Fields.domain, domain);
		boolean noRecruiter = emails.isEmpty();

		if(noRecruiter) {
			CcpJsonRepresentation sessionWithReply = VisSupportSaveRecruiterConversation.reply(json, VisSupportDeleteRecruiterMessages.domainWithoutRecruiters, parameters);
			return sessionWithReply;
		}

		for (String email : emails) {
			CcpBusiness unsubscribe = new VisSupportDeleteRecruiterUnsubscribe(email);
			unsubscribe.execute(json);
			CcpJsonRepresentation recruiterKey = CcpOtherConstants.EMPTY_JSON.put(VisEntityRecruiter.Fields.email, email);
			VisEntityRecruiter.ENTITY.deleteAnyWhere(recruiterKey);
		}
		int total = emails.size();
		CcpJsonRepresentation parametersWithTotal = parameters.put(Fields.total, total);
		CcpJsonRepresentation sessionWithReply = VisSupportSaveRecruiterConversation.reply(json, VisSupportDeleteRecruiterMessages.domainDeleted, parametersWithTotal);
		return sessionWithReply;
	}

	/**
	 * The domain typed, as the recruiters keep it: the styled letters become plain ones, the accents and the capitals go
	 * away, and the rules of the recruiter check it.
	 * @param session the session of the command
	 * @param typedDomain the text typed
	 * @return the domain
	 * @throws CcpErrorFlowDisturb with {@code invalidEmail} when the text is not a valid domain
	 */
	private static String getDomain(CcpJsonRepresentation session, String typedDomain) {
		CcpStringDecorator typedDomainDecorator = new CcpStringDecorator(typedDomain);
		CcpTextDecorator typedDomainAsText = typedDomainDecorator.text();
		CcpTextDecorator plainLettersDomain = typedDomainAsText.replaceStyledLettersByPlainOnes();
		String plainDomain = plainLettersDomain.content;
		String trimmedDomain = plainDomain.trim();
		String lowerDomain = trimmedDomain.toLowerCase();
		String probeAddress = Fields.PROBE_ADDRESS.getValue();
		String probeEmail = probeAddress + lowerDomain;
		CcpStringDecorator probeText = new CcpStringDecorator(probeEmail);
		CcpEmailDecorator probeDecorator = probeText.email();
		CcpEmailDecorator probeWithoutAccents = probeDecorator.stripAccents();
		boolean invalidDomain = false == probeWithoutAccents.isValid();

		if(invalidDomain) {
			CcpJsonRepresentation sessionWithReply = VisSupportSaveRecruiterConversation.reply(session, VisSupportDeleteRecruiterMessages.invalidEmail, trimmedDomain);
			throw new CcpErrorFlowDisturb(sessionWithReply, VisSupportDeleteRecruiterStatus.invalidEmail);
		}

		String supportSource = VisEntityRecruiter.Sources.support.getValue();
		String validProbeEmail = probeWithoutAccents.content;
		CcpJsonRepresentation probeRecruiter = CcpOtherConstants.EMPTY_JSON
				.put(VisEntityRecruiter.Fields.email, validProbeEmail)
				.put(VisEntityRecruiter.Fields.source, supportSource);
		try {
			CcpJsonRepresentation preparedProbe = VisBusinessPrepareRecruiter.INSTANCE.execute(probeRecruiter);
			String domain = preparedProbe.getAsString(VisEntityRecruiter.Fields.domain);
			return domain;
		} catch (CcpJsonValidationError refusedByTheEntity) {
			CcpJsonRepresentation sessionWithReply = VisSupportSaveRecruiterConversation.reply(session, VisSupportDeleteRecruiterMessages.invalidEmail, trimmedDomain);
			throw new CcpErrorFlowDisturb(sessionWithReply, VisSupportDeleteRecruiterStatus.invalidEmail);
		}
	}

	/**
	 * The e-mails of the recruiters, active or inactive, whose domain is exactly the one given, each one once, in
	 * alphabetical order.
	 * @param domain the domain
	 * @return the e-mails
	 */
	private static Set<String> getEmailsOfTheDomain(String domain) {
		CcpQueryOptions recruitersOfTheDomain = CcpQueryOptions.INSTANCE
				.startQuery()
				.startBool()
				.startMust()
				.term(VisEntityRecruiter.Fields.domain, domain)
				.endMustAndBackToBool()
				.endBoolAndBackToQuery()
				.endQueryAndBackToRequest();
		Set<String> emails = new TreeSet<>();
		CcpEntity twinEntity = VisEntityRecruiter.ENTITY.getTwinEntity();
		String scrollTime = Fields.SCROLL_TIME.getValue();
		Consumer<CcpJsonRepresentation> keepTheEmail = recruiter -> emails.add(recruiter.getAsString(VisEntityRecruiter.Fields.email));
		recruitersOfTheDomain.selectFrom(VisEntityRecruiter.ENTITY, twinEntity).consumeQueryResult(scrollTime, PAGE_SIZE, keepTheEmail);
		return emails;
	}
}
