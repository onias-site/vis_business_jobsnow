package com.vis.business.resume;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.function.Supplier;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.dependency.injection.CcpDependencyInjection;
import com.ccp.especifications.db.bulk.CcpErrorBulkEntityRecordNotFound;
import com.ccp.especifications.db.crud.CcpCrud;
import com.ccp.especifications.db.crud.CcpGetEntityId;
import com.ccp.especifications.db.crud.CcpSelectUnionAll;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityMetaData;
import com.ccp.flow.CcpErrorFlowDisturb;
import com.ccp.process.CcpProcessStatusDefault;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.jn.utils.JnDeleteKeysFromCache;
import com.vis.entities.VisEntityAllowLinkedinViewing;
import com.vis.entities.VisEntityResume;
import com.vis.json.fields.validation.VisJsonFieldsRankedResumeKey;
import com.vis.json.fields.validation.VisJsonFieldsSkills;

/**
 * The link "Ver diferença para o meu cv" of the rows of the screen "Meus dados > Rankings" (since 2026-12-10): the skills
 * of the resume of a row compared with the skills of the active resume of the logged-in user, in three lists, each one in
 * alphabetical order: the skills only the resume of the row has, the ones only the resume of the user has, and the ones
 * both have. Every read is by id (OQL): the resume of the user by its e-mail (FSED: an inactive one answers 301, a
 * missing one 404); the resume of the row by the key of the row, its id in {@code vis_resume} or, while it is in
 * {@code vis_allow_linkedin_viewing}, its LinkedIn address (a key of no active resume, or an address not allowed,
 * answers 404).
 */
public class VisBusinessCompareTheSkillsWithTheRankedResume implements CcpBusiness {

	/** The output of this business. */
	public static enum Fields implements CcpJsonFieldName {
		/** Output: the skills only the resume of the row has. */
		onlyInTheRankedResume,
		/** Output: the skills only the resume of the user has. */
		onlyInMyResume,
		/** Output: the skills both resumes have. */
		inBothResumes,
	}

	/** Prefix of a key that is a LinkedIn address, not the id of a resume. */
	enum KeyKinds implements CcpJsonFieldName {
		/** The start of every LinkedIn address. */
		LINKEDIN_PREFIX { public String getValue() { return "https://"; } },
	}

	/** The single instance: the class keeps no state. */
	public static final VisBusinessCompareTheSkillsWithTheRankedResume INSTANCE = new VisBusinessCompareTheSkillsWithTheRankedResume();

	private VisBusinessCompareTheSkillsWithTheRankedResume() {}

	/**
	 * The validation of the input: the e-mail of the user and the key of the row.
	 * @return the validation class
	 */
	public Class<?> getJsonValidationClass() {
		return VisJsonFieldsRankedResumeKey.class;
	}

	/**
	 * Compares the skills of the two resumes.
	 * @param json the session of the user, with their e-mail, and the key of the row
	 * @return {onlyInTheRankedResume, onlyInMyResume, inBothResumes}
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		CcpJsonRepresentation myResume = getMyResume(json);
		String key = json.getAsString(VisJsonFieldsRankedResumeKey.key);
		CcpJsonRepresentation rankedResume = getRankedResume(key);
		TreeSet<String> mySkills = getSkills(myResume);
		TreeSet<String> rankedSkills = getSkills(rankedResume);
		List<String> onlyInTheRankedResume = new ArrayList<>(rankedSkills);
		onlyInTheRankedResume.removeAll(mySkills);
		List<String> onlyInMyResume = new ArrayList<>(mySkills);
		onlyInMyResume.removeAll(rankedSkills);
		List<String> inBothResumes = new ArrayList<>(mySkills);
		inBothResumes.retainAll(rankedSkills);
		CcpJsonRepresentation response = CcpOtherConstants.EMPTY_JSON
				.put(Fields.onlyInTheRankedResume, onlyInTheRankedResume)
				.put(Fields.onlyInMyResume, onlyInMyResume)
				.put(Fields.inBothResumes, inBothResumes);
		return response;
	}

	/**
	 * The active resume of the user, read by id.
	 * @param json the session of the user
	 * @return the resume
	 * @throws CcpErrorFlowDisturb with {@code REDIRECT} (301) when it is inactive and {@code NOT_FOUND} (404) when there is none
	 */
	private CcpJsonRepresentation getMyResume(CcpJsonRepresentation json) {
		String email = json.getAsString(JnJsonCommonsFields.email);
		CcpJsonRepresentation resumeKey = CcpOtherConstants.EMPTY_JSON.put(VisEntityResume.Fields.email, email);
		CcpEntity inactiveResume = VisEntityResume.ENTITY.getTwinEntity();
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
		return resume;
	}

	/**
	 * The active resume of the row of the ranking.
	 * @param key the key of the row: the id of the resume or its allowed LinkedIn address
	 * @return the resume
	 * @throws CcpErrorFlowDisturb with {@code NOT_FOUND} (404) when the key is of no active resume
	 */
	private static CcpJsonRepresentation getRankedResume(String key) {
		String linkedinPrefix = KeyKinds.LINKEDIN_PREFIX.getValue();
		boolean isLinkedin = key.startsWith(linkedinPrefix);

		if(isLinkedin) {
			CcpJsonRepresentation resume = getResumeOfTheAllowedAddress(key);
			return resume;
		}

		CcpEntityMetaData resumeDetails = VisEntityResume.ENTITY.getEntityMetaData();
		CcpCrud crud = CcpDependencyInjection.getDependency(CcpCrud.class);
		try {
			CcpJsonRepresentation resume = crud.getOneById(resumeDetails.entityName, key);
			return resume;
		} catch (CcpErrorBulkEntityRecordNotFound notFound) {
			throw new CcpErrorFlowDisturb(CcpProcessStatusDefault.NOT_FOUND);
		}
	}

	/**
	 * The active resume that uses the LinkedIn address, while the address is in {@code vis_allow_linkedin_viewing}: the
	 * address of a ranking that is not allowed reveals nothing. The resumes of the address and the allowed address are
	 * read in one go (union all by id).
	 * @param linkedinAddress the address, as the ranking shows it
	 * @return the first active resume of the address
	 * @throws CcpErrorFlowDisturb with {@code NOT_FOUND} (404) when the address is not allowed or no active resume uses it
	 */
	private static CcpJsonRepresentation getResumeOfTheAllowedAddress(String linkedinAddress) {
		CcpJsonRepresentation addressKey = VisResumeLinkedinEmails.getAddressKey(linkedinAddress);
		List<String> hashedEmails = VisResumeLinkedinEmails.getEmails(addressKey);
		List<CcpJsonRepresentation> keys = new ArrayList<>();
		for (String hashedEmail : hashedEmails) {
			CcpJsonRepresentation key = CcpOtherConstants.EMPTY_JSON
					.put(VisEntityResume.Fields.email, hashedEmail)
					.put(VisEntityAllowLinkedinViewing.Fields.linkedinAddress, linkedinAddress);
			keys.add(key);
		}
		boolean noResume = keys.isEmpty();

		if(noResume) {
			throw new CcpErrorFlowDisturb(CcpProcessStatusDefault.NOT_FOUND);
		}

		int keysCount = keys.size();
		CcpJsonRepresentation[] keysArray = keys.toArray(new CcpJsonRepresentation[keysCount]);
		CcpCrud crud = CcpDependencyInjection.getDependency(CcpCrud.class);
		CcpSelectUnionAll found = crud.unionAll(keysArray, JnDeleteKeysFromCache.INSTANCE, VisEntityResume.ENTITY, VisEntityAllowLinkedinViewing.ENTITY);
		CcpJsonRepresentation firstKey = keys.get(0);
		boolean notAllowed = false == VisEntityAllowLinkedinViewing.ENTITY.isPresentInThisUnionAll(found, firstKey);

		if(notAllowed) {
			throw new CcpErrorFlowDisturb(CcpProcessStatusDefault.NOT_FOUND);
		}

		for (CcpJsonRepresentation key : keys) {
			boolean inactive = false == VisEntityResume.ENTITY.isPresentInThisUnionAll(found, key);

			if(inactive) {
				continue;
			}

			Supplier<CcpJsonRepresentation> keySupplier = key.getJsonSupplier();
			CcpJsonRepresentation resume = VisEntityResume.ENTITY.getRecordFromUnionAll(found, keySupplier);
			return resume;
		}
		throw new CcpErrorFlowDisturb(CcpProcessStatusDefault.NOT_FOUND);
	}

	/**
	 * The names of the skills of a resume, in alphabetical order, without repetition.
	 * @param resume the resume
	 * @return the skills
	 */
	private static TreeSet<String> getSkills(CcpJsonRepresentation resume) {
		List<CcpJsonRepresentation> skills = resume.getAsJsonList(VisEntityResume.Fields.skill);
		TreeSet<String> names = new TreeSet<>();
		for (CcpJsonRepresentation skill : skills) {
			String name = skill.getAsString(VisJsonFieldsSkills.skill);
			boolean noName = name.isEmpty();

			if(noName) {
				continue;
			}

			names.add(name);
		}
		return names;
	}
}
