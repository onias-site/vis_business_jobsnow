package com.vis.business.job.posting;

import com.ccp.business.CcpBusiness;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.json.defaultvalues.engine.CcpJsonFieldDefaultValuesEngine;
import com.vis.entities.VisEntityJobPosting;

/**
 * Runs first before the save of the job posting ({@code @CcpBeforeSaveFromMainEntity} of {@code VisEntityJobPosting},
 * since 2026-12-16): fills the absent fields that declare a default value in {@code VisEntityJobPosting.Fields}
 * ({@code seniority} {@code pleno}, {@code senior} and {@code especialista}; since 2026-12-17 {@code ddd} empty), whatever saves the job posting: the bot, the
 * endpoint, the screen of the rankings or the automation. The save of an entity only validates its fields; without this
 * business the defaults would never reach the record. Fields already present are kept.
 */
public class VisBusinessPutJobPostingDefaultValues implements CcpBusiness {
	/** The single instance: the class keeps no state. */
	public final static VisBusinessPutJobPostingDefaultValues INSTANCE = new VisBusinessPutJobPostingDefaultValues();

	private VisBusinessPutJobPostingDefaultValues() {}

	/**
	 * Fills the default values of the job posting.
	 * @param json the job posting about to be saved
	 * @return the job posting with the default values of the absent fields
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		CcpJsonRepresentation jsonWithDefaultValues = CcpJsonFieldDefaultValuesEngine.INSTANCE.putDefaultValues(VisEntityJobPosting.Fields.class, json);
		return jsonWithDefaultValues;
	}
}
