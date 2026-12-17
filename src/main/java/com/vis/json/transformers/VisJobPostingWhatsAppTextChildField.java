package com.vis.json.transformers;

import java.util.List;
import java.util.function.Function;

import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonRepresentation;
import com.vis.business.job.posting.VisBusinessJobPostingPublishingMessage;
import com.vis.entities.VisEntityJobPosting;

/**
 * The field {@code description} of the child of the groups of ddd of the job postings ({@code childFieldsProducers}, since
 * 2026-12-17): the text of the job posting with the header and the footer of the publishing in the groups, in plain text,
 * ready to be sent to a WhatsApp group ({@link VisBusinessJobPostingPublishingMessage#getWhatsAppText}). A job posting
 * without ddd is a child of no group, so nothing is produced for it.
 */
public class VisJobPostingWhatsAppTextChildField implements Function<CcpJsonRepresentation, CcpJsonRepresentation>{
	/** The single instance: the class keeps no state. */
	public final static VisJobPostingWhatsAppTextChildField INSTANCE = new VisJobPostingWhatsAppTextChildField();

	private VisJobPostingWhatsAppTextChildField() {}

	/**
	 * The text of the job posting ready for WhatsApp.
	 * @param json the job posting, as stored
	 * @return {@code {"description": <text>}}, empty when the job posting has no ddd
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		List<Object> ddds = json.getAsObjectList(VisEntityJobPosting.Fields.ddd);
		boolean noGroup = ddds.isEmpty();

		if(noGroup) {
			return CcpOtherConstants.EMPTY_JSON;
		}

		String text = VisBusinessJobPostingPublishingMessage.getWhatsAppText(json);
		CcpJsonRepresentation childField = CcpOtherConstants.EMPTY_JSON.put(VisEntityJobPosting.Fields.description, text);
		return childField;
	}
}
