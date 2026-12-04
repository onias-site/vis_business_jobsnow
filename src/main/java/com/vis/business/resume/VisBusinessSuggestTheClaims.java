package com.vis.business.resume;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import com.vis.entities.VisEntityResume;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.json.validations.fields.annotations.CcpJsonCopyFieldValidationsFrom;
import com.ccp.json.validations.fields.annotations.CcpJsonFieldValidatorArray;
import com.ccp.json.validations.fields.annotations.CcpJsonFieldValidatorRequired;
import com.ccp.json.validations.fields.annotations.type.CcpJsonFieldTypeNumberUnsigned;
import com.ccp.json.validations.fields.annotations.type.CcpJsonFieldTypeString;
import com.vis.business.job.posting.VisBusinessFindTheMostCoveredSkills;
import com.vis.business.position.VisBusinessResumesOfTheFilters;
import com.ccp.hash.CcpHashAlgorithm;
import com.ccp.decorators.CcpHashDecorator;
import com.ccp.decorators.CcpStringDecorator;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.vis.business.position.VisBusinessFiltersOfThePosition;
import com.vis.json.fields.validation.VisJsonCommonsFields;
import com.vis.json.fields.validation.VisJsonFieldsResumeFilter;
import com.vis.json.transformers.VisSeniorityType;

/**
 * The suggestion of the CLT and PJ claims of a resume (since 2026-12-03, links "Sugerir pretensão" of the screen
 * {@code meus-dados/sobre-mim}): the average claims of the profiles similar to it, found by the search of resumes of
 * {@code POST /resume-filter} (the groups of {@code jn_grouper} of each ddd and area read by id, filtered by a Painless
 * script inside Elasticsearch, {@link VisBusinessResumesOfTheFilters}), over the filters of {@link VisSimilarProfileFilter}
 * in the order of their priority:
 * <ol>
 * <li>the skills of the resume, or the closest to them: the largest set of them that some resume has
 * ({@link VisBusinessFindTheMostCoveredSkills}, as the job postings of {@code /salvarVaga});</li>
 * <li>the seniority of the years of experience ({@link VisSeniorityType});</li>
 * <li>the ddds of the resume.</li>
 * </ol>
 * The searches go from every filter to the skills alone ({@link #ATTEMPTS}): the seniority and the regions are left out
 * one at a time, the regions first, until the claim of each kind has an average. A resume whose skills no resume has gets
 * no suggestion: the skills are the least the suggestion keeps. The resume of the candidate never counts in its own
 * averages. Each suggestion comes with how many resumes it averaged and the filters it kept.
 */
public class VisBusinessSuggestTheClaims implements CcpBusiness {

	/** The single instance: the class keeps no state. */
	public static final VisBusinessSuggestTheClaims INSTANCE = new VisBusinessSuggestTheClaims();

	private VisBusinessSuggestTheClaims() {}

	/** The searches, from every filter to the skills alone. */
	static final List<List<VisSimilarProfileFilter>> ATTEMPTS = List.of(
			List.of(VisSimilarProfileFilter.skill, VisSimilarProfileFilter.seniority, VisSimilarProfileFilter.ddd),
			List.of(VisSimilarProfileFilter.skill, VisSimilarProfileFilter.seniority),
			List.of(VisSimilarProfileFilter.skill, VisSimilarProfileFilter.ddd),
			List.of(VisSimilarProfileFilter.skill));

	/** The input and the output of this business, with the validation rules of the input. */
	public static enum Fields implements CcpJsonFieldName {
		/** The candidate logged in, whose resume is left out of the averages. */
		@CcpJsonCopyFieldValidationsFrom(JnJsonCommonsFields.class)
		@CcpJsonFieldValidatorRequired
		email,

		/** The area of the resume. */
		@CcpJsonFieldValidatorRequired
		@CcpJsonCopyFieldValidationsFrom(VisJsonCommonsFields.class)
		resumeType,

		/** The ddds of the resume. */
		@CcpJsonFieldValidatorArray(minSize = 1, maxSize = 68)
		@CcpJsonCopyFieldValidationsFrom(VisJsonCommonsFields.class)
		ddd,

		/** The years of experience of the resume. */
		@CcpJsonFieldTypeNumberUnsigned(maxValue = 70)
		experience,

		/** The names of the skills of the resume. */
		@CcpJsonFieldValidatorArray(maxSize = 300)
		@CcpJsonFieldTypeString(minLength = 1, maxLength = 100)
		skill,

		/** The seniority of the years of experience, read by {@link VisSimilarProfileFilter#seniority}. */
		seniority,

		/** The output: the suggested CLT claim, the rounded average; absent when no similar profile informed it. */
		cltSuggestion,

		/** The output: the filters the CLT suggestion kept. */
		cltFilters,

		/** The output: how many resumes informed the CLT claim averaged by the suggestion. */
		cltResumes,

		/** The output: the suggested PJ claim, the rounded average; absent when no similar profile informed it. */
		pjSuggestion,

		/** The output: the filters the PJ suggestion kept. */
		pjFilters,

		/** The output: how many resumes informed the PJ claim averaged by the suggestion. */
		pjResumes,
	}

	public Class<?> getJsonValidationClass() {
		return Fields.class;
	}

	/**
	 * Searches the profiles similar to the resume until each claim has an average.
	 * @param json the area, the ddds, the years of experience and the skills of the resume
	 * @return the suggestions and the filters each one kept; empty when there is none
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		CcpJsonRepresentation similarProfile = getSimilarProfile(json);
		List<String> skills = json.getAsStringList(Fields.skill);
		List<String> possibleSkills = similarProfile.getAsStringList(Fields.skill);
		boolean skillsInformed = false == skills.isEmpty();
		boolean noSkillCovered = possibleSkills.isEmpty();
		if(skillsInformed && noSkillCovered) {
			return CcpOtherConstants.EMPTY_JSON;
		}
		Object resumeType = json.getAsObject(Fields.resumeType);
		String email = json.getAsString(Fields.email);
		CcpStringDecorator emailDecorator = new CcpStringDecorator(email);
		CcpHashDecorator emailHash = emailDecorator.hash();
		String excludedResume = emailHash.asString(CcpHashAlgorithm.SHA1);
		CcpJsonRepresentation suggestions = CcpOtherConstants.EMPTY_JSON;
		Set<String> searchedFilters = new LinkedHashSet<>();
		for (List<VisSimilarProfileFilter> attempt : ATTEMPTS) {
			boolean bothSuggested = suggestions.containsAllFields(Fields.cltSuggestion, Fields.pjSuggestion);
			if(bothSuggested) {
				break;
			}
			CcpJsonRepresentation filters = CcpOtherConstants.EMPTY_JSON.put(VisJsonFieldsResumeFilter.resumeType, resumeType);
			List<String> keptFilters = new ArrayList<>();
			for (VisSimilarProfileFilter filter : attempt) {
				CcpJsonRepresentation filtersWithThisOne = filter.putTheFilter(filters, similarProfile);
				boolean informed = filtersWithThisOne != filters;
				filters = filtersWithThisOne;
				if(false == informed) {
					continue;
				}
				keptFilters.add(filter.name());
			}
			// a filter the resume does not inform makes two attempts the same search
			String filtersText = filters.asUgglyJson();
			boolean alreadySearched = false == searchedFilters.add(filtersText);
			if(alreadySearched) {
				continue;
			}
			// the filters as the position keeps them, plus the resume of the candidate, left out of its own averages
			CcpJsonRepresentation filtersOfThePosition = VisBusinessFiltersOfThePosition.INSTANCE.execute(filters);
			CcpJsonRepresentation searchFilters = filtersOfThePosition.put(VisBusinessResumesOfTheFilters.Fields.excludedResume, excludedResume);
			CcpJsonRepresentation count = VisBusinessResumesOfTheFilters.INSTANCE.execute(searchFilters);
			suggestions = putTheSuggestion(suggestions, count, VisBusinessResumesOfTheFilters.Fields.cltAverage, VisBusinessResumesOfTheFilters.Fields.cltResumes,
					Fields.cltSuggestion, Fields.cltResumes, Fields.cltFilters, keptFilters);
			suggestions = putTheSuggestion(suggestions, count, VisBusinessResumesOfTheFilters.Fields.pjAverage, VisBusinessResumesOfTheFilters.Fields.pjResumes,
					Fields.pjSuggestion, Fields.pjResumes, Fields.pjFilters, keptFilters);
		}
		return suggestions;
	}

	/**
	 * The values of the filters of the similar profiles: the largest set of the skills of the resume that some resume has,
	 * the seniority of its years of experience (absent when not informed) and its ddds.
	 * @param json the input
	 * @return the values of the filters
	 */
	static CcpJsonRepresentation getSimilarProfile(CcpJsonRepresentation json) {
		List<String> skills = json.getAsStringList(Fields.skill);
		// the resume of the candidate has every skill of its own: counted, it would make the set the whole resume
		String email = json.getAsString(Fields.email);
		CcpJsonRepresentation resumeKey = CcpOtherConstants.EMPTY_JSON.put(Fields.email, email);
		CcpJsonRepresentation handledResumeKey = VisEntityResume.ENTITY.getJsonWithHandledPrimaryKey(resumeKey);
		String resumeId = VisEntityResume.ENTITY.calculateId(handledResumeKey);
		Set<String> excludedResumes = Set.of(resumeId);
		List<String> possibleSkills = VisBusinessFindTheMostCoveredSkills.getMostCoveredSkills(skills, excludedResumes);
		List<Object> ddds = json.getAsObjectList(Fields.ddd);
		CcpJsonRepresentation similarProfile = CcpOtherConstants.EMPTY_JSON
				.put(Fields.skill, possibleSkills)
				.put(Fields.ddd, ddds);
		boolean noExperience = false == json.containsAllFields(Fields.experience);
		if(noExperience) {
			return similarProfile;
		}
		Integer years = json.getAsIntegerNumber(Fields.experience);
		for (VisSeniorityType seniority : VisSeniorityType.values()) {
			boolean ofThisSeniority = seniority.containsYears(years);
			if(false == ofThisSeniority) {
				continue;
			}
			return similarProfile.put(Fields.seniority, seniority.name());
		}
		return similarProfile;
	}

	/**
	 * Puts the suggestion of a kind of claim, when it has none yet and the search has its average.
	 * @param suggestions the suggestions so far
	 * @param count the answer of the search
	 * @param average the field of the average in the search
	 * @param averageBase the field of how many resumes the average has, in the search
	 * @param suggestion the field of the suggestion
	 * @param suggestionBase the field of how many resumes the suggestion has
	 * @param filtersField the field of the filters kept by the suggestion
	 * @param keptFilters the filters of the search
	 * @return the suggestions
	 */
	private static CcpJsonRepresentation putTheSuggestion(CcpJsonRepresentation suggestions, CcpJsonRepresentation count, CcpJsonFieldName average,
			CcpJsonFieldName averageBase, Fields suggestion, Fields suggestionBase, Fields filtersField, List<String> keptFilters) {
		boolean alreadySuggested = suggestions.containsAllFields(suggestion);
		if(alreadySuggested) {
			return suggestions;
		}
		boolean noAverage = false == count.containsAllFields(average);
		if(noAverage) {
			return suggestions;
		}
		Double averageValue = count.getAsDoubleNumber(average);
		long rounded = Math.round(averageValue);
		Integer resumes = count.getAsIntegerNumber(averageBase);
		CcpJsonRepresentation suggestionsWithThisOne = suggestions
				.put(suggestion, rounded)
				.put(suggestionBase, resumes)
				.put(filtersField, keptFilters);
		return suggestionsWithThisOne;
	}
}
