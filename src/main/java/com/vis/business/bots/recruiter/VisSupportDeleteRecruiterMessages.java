package com.vis.business.bots.recruiter;

import com.jn.messages.JnSystemMessage;

/**
 * Texts of the {@code deleteRecruiter} command, stored in {@code JnEntitySystemMessage} and seeded by
 * {@code VisEntityRecruiterUnsubscribed} (through {@link VisSupportDeleteRecruiterBotConfiguration}). Every one takes
 * {@code {email}}.
 */
public enum VisSupportDeleteRecruiterMessages implements JnSystemMessage {
	/** The e-mail is not a valid address. */
	invalidEmail,
	/** The recruiter was deleted from both sides and recorded as unsubscribed. */
	deleted,
	/** The e-mail was in neither side; it was recorded as unsubscribed all the same. */
	notRecruiter,
	;
}
