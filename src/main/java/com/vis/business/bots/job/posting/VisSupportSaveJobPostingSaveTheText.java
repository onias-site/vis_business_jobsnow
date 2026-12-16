package com.vis.business.bots.job.posting;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.decorators.CcpStringDecorator;
import com.ccp.decorators.CcpTextDecorator;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.vis.business.telegram.VisTelegramContact;
import com.vis.entities.VisEntityJobPosting;
import com.vis.business.job.posting.VisJobPostingSource;

/**
 * Second step of {@code /saveJobPosting} of the support bot (since 2026-11-26), repeated for each job posting (since
 * 2026-11-27 it is its own next step, until the operator types {@code /sair}): the text typed by the operator,
 * without the spaces around it, from 100 to 3,400 characters (5,000 until 2026-12-03), is saved in
 * {@code vis_job_posting} with the millisecond of the saving. The entity is asynchronous: the save only publishes the text to its queue, whose consumer finds the skills
 * of the text and the resumes that best answer it before writing the record; the step ends with the reply {@code saved}
 * at once. A text of another size is asked again ({@code invalidText}); so is, since 2026-12-03, a text with no way to
 * contact who is responsible for the job posting ({@code withoutContact}): a WhatsApp (a link of it, a number told as
 * WhatsApp or, since 2026-12-07, a Brazilian cell phone), a link of the site where one applies or an e-mail
 * ({@link VisTelegramContact#findEmailLinkOrWhatsApp}).
 * <p>
 * A text that is only an e-mail is not a job posting (since 2026-12-02): it runs the flow of {@code /salvarRh}
 * ({@link VisSupportSaveJobPostingSaveTheRecruiter}), and the command goes back to the job postings after its reply.
 */
public class VisSupportSaveJobPostingSaveTheText implements CcpBusiness {
	/** The single instance: the class keeps no state. */
	public final static VisSupportSaveJobPostingSaveTheText INSTANCE = new VisSupportSaveJobPostingSaveTheText();

	private VisSupportSaveJobPostingSaveTheText() {}

	/** The fewest characters of the text, as the entity. */
	private static final int MIN_LENGTH = 100;

	/** The most characters of the text (since 2026-12-03; 5,000 until then, the most the entity takes). */
	private static final int MAX_LENGTH = 3400;

	/**
	 * Saves the text.
	 * @param json the session, with {@code typedValue}
	 * @return the session with the reply {@code saved}
	 * @throws com.ccp.flow.CcpErrorFlowDisturb with {@code invalidText} or {@code withoutContact}
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		String typedValue = json.getAsString(JnJsonCommonsFields.typedValue);
		// the styled letters of the LinkedIn posts (𝐒𝐨𝐩𝐡𝐢𝐬) become plain ones (since 2026-12-08): the contact, the e-mails
		// of the recruiters and the id of the job posting are found in the plain text
		CcpStringDecorator typedValueDecorator = new CcpStringDecorator(typedValue);
		CcpTextDecorator typedValueAsText = typedValueDecorator.text();
		CcpTextDecorator plainLettersText = typedValueAsText.replaceStyledLettersByPlainOnes();
		String plainText = plainLettersText.content;
		String description = plainText.trim();
		boolean onlyAnEmail = VisSupportSaveJobPostingSaveTheRecruiter.isOnlyAnEmail(description);

		if(onlyAnEmail) {
			return VisSupportSaveJobPostingSaveTheRecruiter.INSTANCE.execute(json);
		}

		int length = description.length();
		boolean invalidLength = length < MIN_LENGTH || length > MAX_LENGTH;

		if(invalidLength) {
			CcpJsonRepresentation parameters = CcpOtherConstants.EMPTY_JSON.put(VisSupportSaveJobPostingConversation.Fields.length, length);
			CcpJsonRepresentation sessionAskingAgain = VisSupportSaveJobPostingConversation.reply(json, VisSupportSaveJobPostingMessages.invalidText, parameters);
			return VisSupportSaveJobPostingStatus.invalidText.throwException(sessionAskingAgain);
		}

		String contact = VisTelegramContact.findEmailLinkOrWhatsApp(description);
		boolean withoutContact = contact.isEmpty();

		if(withoutContact) {
			CcpJsonRepresentation sessionAskingAgain = VisSupportSaveJobPostingConversation.reply(json, VisSupportSaveJobPostingMessages.withoutContact, CcpOtherConstants.EMPTY_JSON);
			return VisSupportSaveJobPostingStatus.withoutContact.throwException(sessionAskingAgain);
		}

		long timestamp = System.currentTimeMillis();
		CcpJsonRepresentation jobPosting = CcpOtherConstants.EMPTY_JSON
				.put(VisEntityJobPosting.Fields.description, description)
				.put(VisEntityJobPosting.Fields.timestamp, timestamp)
				.put(VisEntityJobPosting.Fields.source, VisJobPostingSource.bot.name());
		// the asynchronous writer publishes the record by its key: the postId goes calculated, as the search of resumes does
		CcpJsonRepresentation jobPostingWithTheId = VisEntityJobPosting.ENTITY.getJsonWithHandledPrimaryKey(jobPosting);
		VisEntityJobPosting.ENTITY.save(jobPostingWithTheId);
		CcpJsonRepresentation sessionWithReply = VisSupportSaveJobPostingConversation.reply(json, VisSupportSaveJobPostingMessages.saved, CcpOtherConstants.EMPTY_JSON);
		return sessionWithReply;
	}
}
