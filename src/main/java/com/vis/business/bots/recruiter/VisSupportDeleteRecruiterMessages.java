package com.vis.business.bots.recruiter;

import com.jn.messages.JnSystemMessage;

/**
 * Texts of the {@code deleteRecruiter} command, stored in {@code JnEntitySystemMessage} and seeded by
 * {@code VisEntityRecruiterUnsubscribed} (through {@link VisSupportDeleteRecruiterBotConfiguration}). The texts of an
 * e-mail take {@code {email}}; the ones of a domain (since 2026-12-09) take {@code {domain}}, and {@code {total}} too.
 */
public enum VisSupportDeleteRecruiterMessages implements JnSystemMessage {
	/** The text is neither a valid address nor a valid domain. */
	invalidEmail,
	/** The recruiter was deleted from both sides and recorded as unsubscribed. */
	deleted,
	/** The e-mail was in neither side; it was recorded as unsubscribed all the same. */
	notRecruiter,
	/** Every recruiter of the domain, active or inactive, was deleted and recorded as unsubscribed (since 2026-12-09). */
	domainDeleted,
	/** No recruiter, active or inactive, has the domain; nothing was written (since 2026-12-09). */
	domainWithoutRecruiters,
	;
}
