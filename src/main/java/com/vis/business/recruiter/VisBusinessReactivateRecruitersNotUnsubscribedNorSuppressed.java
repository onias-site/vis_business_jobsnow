package com.vis.business.recruiter;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import com.ccp.business.CcpBusiness;
import com.ccp.decorators.CcpHashDecorator;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.decorators.CcpStringDecorator;
import com.ccp.especifications.db.query.CcpQueryOptions;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.hash.CcpHashAlgorithm;
import com.jn.entities.JnEntityEmailSuppressed;
import com.vis.entities.VisEntityRecruiter;
import com.vis.entities.VisEntityRecruiterUnsubscribed;

/**
 * Brings back to {@code vis_recruiter} every inactive recruiter ({@code vis_inactive_recruiter}) who neither unsubscribed
 * ({@code vis_recruiter_unsubscribed}) nor has the address suppressed by the e-mail provider ({@code jn_email_suppressed}),
 * remaking their groups in {@code jn_grouper}. Runs on the 8th, the 18th and the 28th of each month at 03:00, as the Cloud Run Job
 * {@code jobsnow-reativacao-dos-recrutadores} (since 2026-12-02; on these days since 2026-12-07), so that the recruiters inactivated by the e-mail of
 * resumes (no view for too long, or a recipient who never viewed) get new chances.
 * <p>Each recruiter goes back by the delete on the twin, the same path of a view of a resume
 * ({@link VisBusinessReactivateRecruiterWhoViewed}): the decorators of the entity move the stored record and correct the
 * counters of the sources ({@code VisEntityVirtualRecruiterSourceCounter}) and of the domains
 * ({@code VisEntityVirtualRecruiterDomainCounter}). The domains of the reactivated recruiters are
 * then added again to the groups of their initials ({@link VisRecruiterDomainGroups}), keeping the children already
 * there. Running it again changes nothing: the twin keeps only who must stay inactive.
 * <p>Input: optionally {@code recruiters}, the e-mails the run is restricted to (support and tests); every inactive
 * recruiter when absent. Output: the input with the counters of the run.
 */
public class VisBusinessReactivateRecruitersNotUnsubscribedNorSuppressed implements CcpBusiness {
	/** The single instance: the class keeps no state. */
	public final static VisBusinessReactivateRecruitersNotUnsubscribedNorSuppressed INSTANCE = new VisBusinessReactivateRecruitersNotUnsubscribedNorSuppressed();

	private VisBusinessReactivateRecruitersNotUnsubscribedNorSuppressed() {}

	/** How many records each page of the scroll brings. */
	private static final int PAGE_SIZE = 1000;

	/**
	 * Runs the business described in the class documentation.
	 * @param json optionally the e-mails the run is restricted to
	 * @return the input with the counters of the run
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		List<String> restrictedTo = json.getOrDefault(JsonFieldNames.recruiters, () -> List.of());
		Set<String> unsubscribed = getEmailHashes(VisEntityRecruiterUnsubscribed.ENTITY, VisEntityRecruiterUnsubscribed.Fields.email);
		Set<String> suppressed = getEmailHashes(JnEntityEmailSuppressed.ENTITY, JnEntityEmailSuppressed.Fields.email);
		List<CcpJsonRepresentation> inactiveRecruiters = getInactiveRecruiters(restrictedTo);

		List<CcpJsonRepresentation> toReactivate = new ArrayList<>();
		int keptUnsubscribed = 0;
		int keptSuppressed = 0;
		for (CcpJsonRepresentation recruiter : inactiveRecruiters) {
			String email = recruiter.getAsString(VisEntityRecruiter.Fields.email);
			String emailHash = getSha1OfTheEmail(email);
			boolean isUnsubscribed = unsubscribed.contains(emailHash);
			if(isUnsubscribed) {
				keptUnsubscribed++;
				continue;
			}
			boolean isSuppressed = suppressed.contains(emailHash);
			if(isSuppressed) {
				keptSuppressed++;
				continue;
			}
			toReactivate.add(recruiter);
		}

		CcpEntity twinEntity = VisEntityRecruiter.ENTITY.getTwinEntity();
		// deleting from the twin moves the given record back to the recruiters, with the decorators of the entity
		toReactivate.forEach(recruiter -> twinEntity.delete(recruiter));
		VisRecruiterDomainGroups domainGroups = new VisRecruiterDomainGroups(toReactivate);
		domainGroups.addToTheGroups();

		int inactiveFound = inactiveRecruiters.size();
		int reactivated = toReactivate.size();
		CcpJsonRepresentation counters = json
				.put(JsonFieldNames.inactiveRecruitersFound, inactiveFound)
				.put(JsonFieldNames.recruitersReactivated, reactivated)
				.put(JsonFieldNames.keptForTheUnsubscription, keptUnsubscribed)
				.put(JsonFieldNames.keptForTheSuppression, keptSuppressed);
		return counters;
	}

	/**
	 * The inactive recruiters, as stored in the twin.
	 * @param restrictedTo the e-mails the run is restricted to; empty for every inactive recruiter
	 * @return the stored records
	 */
	private static List<CcpJsonRepresentation> getInactiveRecruiters(List<String> restrictedTo) {
		List<CcpJsonRepresentation> inactiveRecruiters = new ArrayList<>();
		CcpEntity twinEntity = VisEntityRecruiter.ENTITY.getTwinEntity();
		CcpQueryOptions everyInactiveRecruiter = CcpQueryOptions.INSTANCE.matchAll();
		String scrollTime = JsonFieldNames.SCROLL_TIME.getValue();
		Consumer<CcpJsonRepresentation> keepTheRecruiter = inactiveRecruiters::add;
		everyInactiveRecruiter.selectFrom(twinEntity).consumeQueryResult(scrollTime, PAGE_SIZE, keepTheRecruiter);
		boolean everyRecruiter = restrictedTo.isEmpty();

		if(everyRecruiter) {
			return inactiveRecruiters;
		}

		inactiveRecruiters.removeIf(recruiter -> false == restrictedTo.contains(recruiter.getAsString(VisEntityRecruiter.Fields.email)));
		return inactiveRecruiters;
	}

	/**
	 * The hashes of the e-mails kept by an entity whose {@code email} is stored as its SHA-1.
	 * @param entity the entity read whole
	 * @param emailField the field of the hash
	 * @return the hashes
	 */
	private static Set<String> getEmailHashes(CcpEntity entity, CcpJsonFieldName emailField) {
		Set<String> emailHashes = new HashSet<>();
		CcpQueryOptions everyRecord = CcpQueryOptions.INSTANCE.matchAll();
		String scrollTime = JsonFieldNames.SCROLL_TIME.getValue();
		Consumer<CcpJsonRepresentation> keepTheHash = record -> emailHashes.add(record.getAsString(emailField));
		everyRecord.selectFrom(entity).consumeQueryResult(scrollTime, PAGE_SIZE, keepTheHash);
		return emailHashes;
	}

	/** The SHA-1 of an e-mail, as the transformers of the entities store it. */
	private static String getSha1OfTheEmail(String email) {
		CcpStringDecorator emailDecorator = new CcpStringDecorator(email);
		CcpHashDecorator emailHashDecorator = emailDecorator.hash();
		String emailHash = emailHashDecorator.asString(CcpHashAlgorithm.SHA1);
		return emailHash;
	}

	/** The fields of the input and of the output, and the constants of the queries. */
	enum JsonFieldNames implements CcpJsonFieldName{
		/** The e-mails of the recruiters the run is restricted to (support and tests); every inactive recruiter when absent. */
		recruiters,
		/** How many inactive recruiters the run read. */
		inactiveRecruitersFound,
		/** How many recruiters went back to {@code vis_recruiter}. */
		recruitersReactivated,
		/** How many stayed inactive for being in {@code vis_recruiter_unsubscribed}. */
		keptForTheUnsubscription,
		/** How many stayed inactive for being in {@code jn_email_suppressed}. */
		keptForTheSuppression,
		/** How long each page of the scroll is kept. */
		SCROLL_TIME { public String getValue() { return "1m"; } },
	}
}
