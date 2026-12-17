package com.vis.business.job.posting;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.json.validations.fields.annotations.CcpJsonCopyFieldValidationsFrom;
import com.ccp.json.validations.fields.annotations.CcpJsonFieldValidatorRequired;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.jn.utils.JnGroupers;
import com.vis.entities.VisEntityJobPosting;
import com.vis.entities.VisEntityVirtualJobPostingDddHour;
import com.vis.json.fields.validation.VisJsonCommonsFields;
import com.vis.json.transformers.VisJobPostingDddHourCombinations;

/**
 * The job postings of a ddd (10 is the home office) saved in the last 24 hours (since 2026-12-17), for the automation that
 * sends the remote ones to a WhatsApp group, {@code GET /resume/{email}/job-postings/ddd/{ddd}}, by the API key of the
 * job postings: read by id (OQL), in one round trip, from the groups of {@code jn_grouper} of the ddd in the current hour
 * and in the 24 before it ({@code vis_virtual_job_posting_ddd_hour}), the ones older than 24 hours left out.
 * <p>
 * Output: {@code ddd}, {@code total} and {@code jobPostings}, the newest first, each one with {@code id},
 * {@code timestamp} (the millisecond of the saving) and {@code description}, the text ready to be sent, with the header
 * and the footer of the publishing in the groups.
 */
public class VisBusinessJobPostingsOfTheDdd implements CcpBusiness {

	/** The input of the business. */
	public static enum Fields implements CcpJsonFieldName {
		/** The region, 10 for the home office, validated as in {@code VisJsonCommonsFields}. */
		@CcpJsonFieldValidatorRequired
		@CcpJsonCopyFieldValidationsFrom(VisJsonCommonsFields.class)
		ddd,
	}

	/** The output of the business. */
	public static enum ResponseFields implements CcpJsonFieldName {
		/** How many job postings were found. */
		total,
		/** The job postings, the newest first. */
		jobPostings,
	}

	/** For how many hours a job posting stays in the groups of its ddds. */
	public static final int HOURS = 24;

	/** One hour, in milliseconds. */
	public static final long ONE_HOUR = 3_600_000L;

	/** The single instance: the class keeps no state. */
	public static final VisBusinessJobPostingsOfTheDdd INSTANCE = new VisBusinessJobPostingsOfTheDdd();

	private VisBusinessJobPostingsOfTheDdd() {}

	public Class<?> getJsonValidationClass() {
		return Fields.class;
	}

	/**
	 * Lists the job postings of the ddd saved in the last 24 hours.
	 * @param json the {@code ddd}
	 * @return the job postings, the newest first, possibly none
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		Integer ddd = json.getAsIntegerNumber(Fields.ddd);
		long now = System.currentTimeMillis();
		long start = now - HOURS * ONE_HOUR;
		List<String> parentIds = new ArrayList<>();
		for (int hoursBefore = 0; hoursBefore <= HOURS; hoursBefore++) {
			long momentOfTheHour = now - hoursBefore * ONE_HOUR;
			CcpJsonRepresentation group = VisJobPostingDddHourCombinations.getGroupOfTheHour(ddd, momentOfTheHour);
			String parentId = VisEntityVirtualJobPostingDddHour.ENTITY.calculateId(group);
			parentIds.add(parentId);
		}
		String parentName = VisEntityVirtualJobPostingDddHour.ENTITY.getEntityMetaData().entityName;
		String childName = VisEntityJobPosting.ENTITY.getEntityMetaData().entityName;
		Map<String, List<String>> childrenByParentId = JnGroupers.getChildrenOfGroups(parentName, childName, parentIds);
		Collection<List<String>> childrenOfEachHour = childrenByParentId.values();
		List<CcpJsonRepresentation> jobPostings = new ArrayList<>();
		for (List<String> children : childrenOfEachHour) {
			List<CcpJsonRepresentation> jobPostingsOfTheHour = getValidJobPostings(children, start);
			jobPostings.addAll(jobPostingsOfTheHour);
		}
		Comparator<CcpJsonRepresentation> bySaving = Comparator.comparing(jobPosting -> jobPosting.getAsLongNumber(JnJsonCommonsFields.timestamp));
		Comparator<CcpJsonRepresentation> newestFirst = bySaving.reversed();
		jobPostings.sort(newestFirst);
		int total = jobPostings.size();
		CcpJsonRepresentation response = CcpOtherConstants.EMPTY_JSON
				.put(Fields.ddd, ddd)
				.put(ResponseFields.total, total)
				.put(ResponseFields.jobPostings, jobPostings);
		return response;
	}

	/**
	 * The job postings of a group saved from a moment on.
	 * @param children the children of the group, JSON texts
	 * @param start the first millisecond of the 24 hours
	 * @return the job postings
	 */
	private static List<CcpJsonRepresentation> getValidJobPostings(List<String> children, long start) {
		List<CcpJsonRepresentation> jobPostings = new ArrayList<>();
		for (String childText : children) {
			CcpJsonRepresentation child = new CcpJsonRepresentation(childText);
			// the number of a parsed json is a decimal: the millisecond goes back to an integer
			Long timestamp = child.getAsLongNumber(JnJsonCommonsFields.timestamp);
			boolean expired = timestamp < start;

			if(expired) {
				continue;
			}

			CcpJsonRepresentation jobPosting = child.put(JnJsonCommonsFields.timestamp, timestamp);
			jobPostings.add(jobPosting);
		}
		return jobPostings;
	}
}
