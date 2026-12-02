package com.vis.business.bots.job.posting;

import java.util.Set;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpEmailDecorator;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.decorators.CcpStringDecorator;
import com.ccp.flow.CcpErrorFlowDisturb;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.jn.json.fields.validation.JnJsonInstantMessengerFields;
import com.vis.business.bots.recruiter.VisSupportSaveRecruiter;

/**
 * The text of {@code /salvarVaga} that is only an e-mail (since 2026-12-02): instead of a job posting, the command borrows
 * the flow of {@code /salvarRh} ({@link VisSupportSaveRecruiter}) with that e-mail, and goes back to the job postings
 * after its reply:
 * <ul>
 * <li>a new recruiter is saved and the reply of {@code /salvarRh} goes with the question of the next job posting;</li>
 * <li>an active or inactive recruiter throws the question of {@code /salvarRh} ({@code askInactivation},
 * {@code askReactivation}), which the {@code stepFlow} of the step of the text sends to the borrowed steps of the
 * confirmation ({@link VisSupportSaveJobPostingSteps#saveJobPostingConfirmRecruiterInactivation},
 * {@link VisSupportSaveJobPostingSteps#saveJobPostingConfirmRecruiterReactivation}): the engines of {@code /salvarRh},
 * whose end of the conversation leads back to the step of the text, the question of the next job posting
 * ({@code nextJobPostingQuestion}, kept in the session) after their reply.</li>
 * </ul>
 */
public class VisSupportSaveJobPostingSaveTheRecruiter implements CcpBusiness {
	/** The single instance: the class keeps no state. */
	public final static VisSupportSaveJobPostingSaveTheRecruiter INSTANCE = new VisSupportSaveJobPostingSaveTheRecruiter();

	private VisSupportSaveJobPostingSaveTheRecruiter() {}

	/**
	 * Whether the text is only an e-mail: the single address found in it (without accents and in lower case) is the whole
	 * text.
	 * @param text the text typed, without the spaces around it
	 * @return {@code true} when the text is only an e-mail
	 */
	static boolean isOnlyAnEmail(String text) {
		String lowerText = text.toLowerCase();
		CcpStringDecorator textDecorator = new CcpStringDecorator(lowerText);
		CcpEmailDecorator emailDecorator = textDecorator.email();
		CcpEmailDecorator emailWithoutAccents = emailDecorator.stripAccents();
		String normalizedText = emailWithoutAccents.getContent();
		Set<String> addressesInTheText = emailDecorator.findAllInText();
		boolean onlyAnEmail = addressesInTheText.contains(normalizedText);
		return onlyAnEmail;
	}

	/**
	 * Runs {@code /salvarRh} with the e-mail typed.
	 * @param json the session, with {@code typedValue}
	 * @return the session with the reply {@code saved} of {@code /salvarRh} and the question of the next job posting
	 * @throws CcpErrorFlowDisturb with the status of {@code /salvarRh}: {@code invalidEmail}, {@code askInactivation} or
	 * {@code askReactivation}
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		String typedValue = json.getAsString(JnJsonCommonsFields.typedValue);
		String email = typedValue.trim();
		String nextJobPostingQuestion = VisSupportSaveJobPostingConversation.getText(json, VisSupportSaveJobPostingMessages.askTheNextText, CcpOtherConstants.EMPTY_JSON);
		CcpJsonRepresentation sessionWithTheEmail = json
				.put(JnJsonCommonsFields.email, email)
				.put(VisSupportSaveJobPostingConversation.Fields.nextJobPostingQuestion, nextJobPostingQuestion);
		CcpJsonRepresentation sessionWithTheReplyOfTheRecruiter = VisSupportSaveRecruiter.INSTANCE.execute(sessionWithTheEmail);
		String replyOfTheRecruiter = sessionWithTheReplyOfTheRecruiter.getAsString(JnJsonInstantMessengerFields.botReply);
		String reply = replyOfTheRecruiter + nextJobPostingQuestion;
		CcpJsonRepresentation sessionWithReply = sessionWithTheReplyOfTheRecruiter.put(JnJsonInstantMessengerFields.botReply, reply);
		return sessionWithReply;
	}
}
