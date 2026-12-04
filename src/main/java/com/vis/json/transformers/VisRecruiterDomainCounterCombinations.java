package com.vis.json.transformers;

import java.util.List;
import java.util.function.Function;

import com.ccp.decorators.CcpJsonRepresentation;
import com.vis.entities.VisEntityVirtualRecruiterDomainCounter;

/**
 * Produces the group of {@code VisEntityVirtualRecruiterDomainCounter} a recruiter is counted in: the domain of its
 * e-mail in lower case, or {@code freelancer} when it is a non-professional one ({@link VisViewedResumeRecruiterDomain},
 * the same key the views and the notices to the owners of the resumes use).
 */
public class VisRecruiterDomainCounterCombinations implements Function<CcpJsonRepresentation, List<CcpJsonRepresentation>>{
	/** The single instance: the class keeps no state. */
	public final static VisRecruiterDomainCounterCombinations INSTANCE = new VisRecruiterDomainCounterCombinations();

	private VisRecruiterDomainCounterCombinations() {}

	/**
	 * The combination of the domain of the recruiter.
	 * @param json the recruiter as stored, with its {@code email}
	 * @return the combination
	 */
	public List<CcpJsonRepresentation> apply(CcpJsonRepresentation json) {
		String domain = VisViewedResumeRecruiterDomain.INSTANCE.apply(json);
		CcpJsonRepresentation combination = VisEntityVirtualRecruiterDomainCounter.getCombination(domain);
		return List.of(combination);
	}
}
