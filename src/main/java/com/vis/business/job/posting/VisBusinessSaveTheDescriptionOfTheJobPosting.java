package com.vis.business.job.posting;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.dependency.injection.CcpDependencyInjection;
import com.ccp.especifications.db.crud.CcpCrud;
import com.ccp.especifications.db.crud.CcpSelectUnionAll;
import com.jn.utils.JnDeleteKeysFromCache;
import com.vis.entities.VisEntityJobPosting;
import com.vis.entities.VisEntityResumeFilterDescription;

/**
 * Fifth business before the save of {@code vis_job_posting} (since 2026-11-27): the text of the job posting is shared with
 * the filters of its resumes, as the screen {@code curriculos/buscar} does with "Copiar este link para enviar para
 * alguém", in {@code vis_resume_filter_description} under the id of the filters and the e-mail of the job postings. The
 * id is the one of {@link VisBusinessSaveTheResumeFilterOfTheJobPosting}: since 2026-12-08, with a contact in the text,
 * the id of the filters followed by {@code _} and the SHA-1 of the contact, so that only the same skills with the same
 * contact repeat a text. With no filters (no resume has any skill of the text) it throws
 * {@link VisErrorJobPostingDescriptionNotSaved}, which cancels the save of the job posting and the e-mail to its
 * recruiters.
 * <p>
 * When the filters already have a text, the job posting is the same one sent again, usually with more text (since
 * 2026-12-15; refused until then): a job posting of {@code /salvarVaga} (the record has a {@code postId}) updates it. The
 * new text replaces the earlier one under the filters (the link shows the new text), and the earlier job posting, whose id
 * is the one of the earlier text, is deleted through its entity, which takes it out of its groups and counters; the new
 * one goes on to be saved. The same text sent again has nothing to update and is refused, as before (saved again, it would
 * be published again). The job postings of the groups ({@code vis_instant_message_position_reply}, no {@code postId}) are
 * still refused, as before.
 */
public class VisBusinessSaveTheDescriptionOfTheJobPosting implements CcpBusiness {

	/** The single instance: the class keeps no state. */
	public static final VisBusinessSaveTheDescriptionOfTheJobPosting INSTANCE = new VisBusinessSaveTheDescriptionOfTheJobPosting();

	private VisBusinessSaveTheDescriptionOfTheJobPosting() {}

	/**
	 * Saves the text under the filters of its resumes, replacing the earlier job posting of the same filters.
	 * @param json the job posting, with {@code filterId} when there are filters
	 * @return the job posting as it came
	 * @throws VisErrorJobPostingDescriptionNotSaved when there are no filters, when the filters of a job posting of a group
	 * already have a text, or when they already have this same text
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		// a job posting of another area than technology (since 2026-12-16) has no search of resumes and no description of
		// filters: it is saved as it is
		boolean anotherArea = false == VisBusinessClassifyTheAreaOfTheJobPosting.isOfTechnology(json);

		if(anotherArea) {
			return json;
		}

		boolean noFilters = false == json.containsAllFields(VisBusinessSaveTheResumeFilterOfTheJobPosting.Fields.filterId);

		if(noFilters) {
			throw new VisErrorJobPostingDescriptionNotSaved(json);
		}

		String filterId = json.getAsString(VisBusinessSaveTheResumeFilterOfTheJobPosting.Fields.filterId);
		String description = json.getAsString(VisEntityJobPosting.Fields.description);
		String sharingEmail = VisBusinessSaveTheResumeFilterOfTheJobPosting.Constants.SHARING_EMAIL.getValue();
		CcpJsonRepresentation sharedDescription = CcpOtherConstants.EMPTY_JSON
				.put(VisEntityResumeFilterDescription.Fields.filterId, filterId)
				.put(VisEntityResumeFilterDescription.Fields.email, sharingEmail)
				.put(VisEntityResumeFilterDescription.Fields.description, description);
		// read by id before the save, which would merge the new text over the earlier one: the earlier text gives the id of
		// the earlier job posting; the union all calculates the id as the entity does (the e-mail in hash, the week)
		CcpCrud crud = CcpDependencyInjection.getDependency(CcpCrud.class);
		CcpSelectUnionAll found = crud.unionAll(sharedDescription, JnDeleteKeysFromCache.INSTANCE, VisEntityResumeFilterDescription.ENTITY);
		CcpJsonRepresentation earlierDescription = VisEntityResumeFilterDescription.ENTITY.getRecordFromUnionAll(found, sharedDescription.getJsonSupplier());
		boolean firstText = earlierDescription.isEmpty();
		if(firstText) {
			VisEntityResumeFilterDescription.ENTITY.save(sharedDescription);
			return json;
		}

		boolean jobPostingOfAGroup = false == json.containsAllFields(VisEntityJobPosting.Fields.postId);

		if(jobPostingOfAGroup) {
			throw new VisErrorJobPostingDescriptionNotSaved(json);
		}

		String earlierText = earlierDescription.getAsString(VisEntityResumeFilterDescription.Fields.description);
		CcpJsonRepresentation earlierJobPosting = CcpOtherConstants.EMPTY_JSON.put(VisEntityJobPosting.Fields.description, earlierText);
		CcpJsonRepresentation earlierJobPostingWithTheId = VisEntityJobPosting.ENTITY.getJsonWithHandledPrimaryKey(earlierJobPosting);
		String earlierPostId = earlierJobPostingWithTheId.getAsString(VisEntityJobPosting.Fields.postId);
		String postId = json.getAsString(VisEntityJobPosting.Fields.postId);
		boolean sameText = earlierPostId.equals(postId);

		if(sameText) {
			throw new VisErrorJobPostingDescriptionNotSaved(json);
		}

		VisEntityResumeFilterDescription.ENTITY.save(sharedDescription);
		// the earlier job posting leaves its groups and counters through its entity; absent (already purged, or the text of a
		// job posting of a group), the delete finds nothing
		VisEntityJobPosting.ENTITY.delete(earlierJobPostingWithTheId);
		return json;
	}
}
