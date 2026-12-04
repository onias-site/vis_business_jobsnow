package com.vis.json.transformers;

import java.util.List;
import java.util.function.Function;

import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;

/**
 * The key of the counter of the recruiters by domain ({@code counterKeyClass} of a {@code @CcpEntityGrouperChildCounter}
 * counted by {@code JnGrouperChildCurrentCounterEntityBeforeWrite}): always {@code recruiters}, so the child of the group
 * of a domain is {@code {"recruiters": <how many active recruiters have it>}}.
 */
public class VisRecruiterDomainCounterKeys implements Function<CcpJsonRepresentation, List<String>>{
	/** The single instance: the class keeps no state. */
	public final static VisRecruiterDomainCounterKeys INSTANCE = new VisRecruiterDomainCounterKeys();

	private VisRecruiterDomainCounterKeys() {}

	/** The keys of the counters. */
	public enum Keys implements CcpJsonFieldName {
		/** How many active recruiters have the domain of the group. */
		recruiters,
	}

	/**
	 * The only key, whatever the recruiter: the group it is counted in is its domain.
	 * @param json the recruiter as stored
	 * @return the key {@code recruiters}
	 */
	public List<String> apply(CcpJsonRepresentation json) {
		String key = Keys.recruiters.getValue();
		return List.of(key);
	}
}
