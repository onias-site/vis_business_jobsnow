package com.vis.business.job.posting;

import java.util.List;

import com.ccp.business.CcpBusiness;
import com.ccp.decorators.CcpJsonRepresentation;
import com.vis.entities.VisEntityJobPosting;

/**
 * The default value of the {@code ddd} of a job posting ({@code jsonProducer} of its {@code @CcpJsonFieldDefaultValue},
 * since 2026-12-17): the empty list, a job posting whose region was not informed.
 */
public class VisBusinessPutTheEmptyDddOfTheJobPosting implements CcpBusiness {
	/** The single instance: the class keeps no state. */
	public final static VisBusinessPutTheEmptyDddOfTheJobPosting INSTANCE = new VisBusinessPutTheEmptyDddOfTheJobPosting();

	private VisBusinessPutTheEmptyDddOfTheJobPosting() {}

	/**
	 * Puts the empty list in the {@code ddd}.
	 * @param json the job posting without {@code ddd}
	 * @return the job posting with the empty {@code ddd}
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		List<Integer> noDdd = List.of();
		CcpJsonRepresentation jobPosting = json.put(VisEntityJobPosting.Fields.ddd, noDdd);
		return jobPosting;
	}
}
