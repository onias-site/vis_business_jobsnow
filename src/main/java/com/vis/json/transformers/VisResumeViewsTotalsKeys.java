package com.vis.json.transformers;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import com.ccp.decorators.CcpJsonRepresentation;
import com.vis.business.resume.VisResumeViewsTotals;
import com.vis.entities.VisEntityViewedResume;

/**
 * Produces the keys a view of a resume may be counted under in the group of the totals of views
 * ({@code VisEntityVirtualResumeViewsTotals}), for {@code JnGrouperChildPreferredCounterOnBothSidesEntityBeforeWrite}:
 * first the viewed LinkedIn address, readable (counted when it is already a key of the group, that is, while its viewing
 * is allowed), then the ids in {@code vis_resume} of the resumes that use it (counted otherwise). The group, not this
 * producer, chooses, so nothing here reads {@code vis_allow_linkedin_viewing}.
 */
public class VisResumeViewsTotalsKeys implements Function<CcpJsonRepresentation, List<String>>{
	/** The single instance: the class keeps no state. */
	public final static VisResumeViewsTotalsKeys INSTANCE = new VisResumeViewsTotalsKeys();

	private VisResumeViewsTotalsKeys() {}

	/**
	 * The address and the ids of the resumes that use it.
	 * @param json the view, its LinkedIn address as it came
	 * @return the address first, then the ids of the resumes
	 */
	public List<String> apply(CcpJsonRepresentation json) {
		String linkedinAddress = json.getAsString(VisEntityViewedResume.Fields.linkedin);
		List<String> resumeIds = VisResumeViewsTotals.getResumeIds(linkedinAddress);
		List<String> keys = new ArrayList<>();
		keys.add(linkedinAddress);
		keys.addAll(resumeIds);
		return keys;
	}
}
