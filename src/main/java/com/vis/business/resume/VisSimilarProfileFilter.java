package com.vis.business.resume;

import java.util.List;

import com.ccp.decorators.CcpJsonRepresentation;
import com.vis.business.job.posting.VisBusinessSaveTheResumeFilterOfTheJobPosting;
import com.vis.json.fields.validation.VisJsonFieldsResumeFilter;

/**
 * The filters of the profiles similar to a resume, whose claims give the suggestion of its claims (since 2026-12-03), in
 * the order of their priority: the skills, then the seniority, then the regions. Each one puts its filter in the filters
 * of the search of resumes ({@code POST /resume-filter}), when the resume informs it.
 */
public enum VisSimilarProfileFilter {
	/** The largest set of the skills of the resume that some resume has, all of them required. */
	skill {
		public CcpJsonRepresentation putTheFilter(CcpJsonRepresentation filters, CcpJsonRepresentation similarProfile) {
			List<String> possibleSkills = similarProfile.getAsStringList(VisBusinessSuggestTheClaims.Fields.skill);
			boolean noSkill = possibleSkills.isEmpty();
			if(noSkill) {
				return filters;
			}
			List<CcpJsonRepresentation> requiredSkills = VisBusinessSaveTheResumeFilterOfTheJobPosting.getRequiredSkills(possibleSkills);
			CcpJsonRepresentation filtersWithTheSkills = filters.put(VisJsonFieldsResumeFilter.skill, requiredSkills);
			return filtersWithTheSkills;
		}
	},
	/** The seniority of the years of experience of the resume. */
	seniority {
		public CcpJsonRepresentation putTheFilter(CcpJsonRepresentation filters, CcpJsonRepresentation similarProfile) {
			boolean noSeniority = false == similarProfile.containsAllFields(VisBusinessSuggestTheClaims.Fields.seniority);
			if(noSeniority) {
				return filters;
			}
			String seniorityName = similarProfile.getAsString(VisBusinessSuggestTheClaims.Fields.seniority);
			List<String> seniorities = List.of(seniorityName);
			CcpJsonRepresentation filtersWithTheSeniority = filters.put(VisJsonFieldsResumeFilter.seniority, seniorities);
			return filtersWithTheSeniority;
		}
	},
	/** The ddds of the resume. */
	ddd {
		public CcpJsonRepresentation putTheFilter(CcpJsonRepresentation filters, CcpJsonRepresentation similarProfile) {
			List<Object> ddds = similarProfile.getAsObjectList(VisBusinessSuggestTheClaims.Fields.ddd);
			boolean noDdd = ddds.isEmpty();
			if(noDdd) {
				return filters;
			}
			CcpJsonRepresentation filtersWithTheDdds = filters.put(VisJsonFieldsResumeFilter.ddd, ddds);
			return filtersWithTheDdds;
		}
	},
	;

	/**
	 * Puts this filter in the filters of the search, when the profile informs it.
	 * @param filters the filters of the search so far
	 * @param similarProfile the values of the resume: the possible skills, the seniority and the ddds
	 * @return the filters, with this one when informed
	 */
	public abstract CcpJsonRepresentation putTheFilter(CcpJsonRepresentation filters, CcpJsonRepresentation similarProfile);
}
