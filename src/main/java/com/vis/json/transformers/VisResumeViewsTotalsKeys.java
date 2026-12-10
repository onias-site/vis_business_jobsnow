package com.vis.json.transformers;


import java.util.List;
import java.util.function.Function;

import com.ccp.decorators.CcpJsonRepresentation;
import com.vis.business.resume.VisResumeTotals;
import com.vis.entities.VisEntityViewedResume;

/**
 * Produces the keys of a view of a resume in the group of the totals of views of its month
 * ({@code VisEntityVirtualResumeViewsTotals}), for {@code JnGrouperChildPreferredCounterOnBothSidesEntityBeforeWrite}:
 * first the key counted, the viewed LinkedIn address, readable, while it is in {@code vis_allow_linkedin_viewing},
 * otherwise the id in {@code vis_resume} of the active resume that uses it; then the other keys of the same resume,
 * whose counters the first one takes over ({@link VisResumeTotals#getCountingKeys}). Since 2026-12-10 this producer, not
 * the group, chooses, so the group of a new month counts under the right key at once; an address of no active resume
 * produces no key and the view is not counted.
 */
public class VisResumeViewsTotalsKeys implements Function<CcpJsonRepresentation, List<String>>{
	/** The single instance: the class keeps no state. */
	public final static VisResumeViewsTotalsKeys INSTANCE = new VisResumeViewsTotalsKeys();

	private VisResumeViewsTotalsKeys() {}

	/**
	 * The key counted, then the other keys of the same resume.
	 * @param json the view, its LinkedIn address as it came
	 * @return the keys, empty when no active resume uses the address
	 */
	public List<String> apply(CcpJsonRepresentation json) {
		String linkedinAddress = json.getAsString(VisEntityViewedResume.Fields.linkedin);
		List<String> keys = VisResumeTotals.getCountingKeys(linkedinAddress);
		return keys;
	}
}
