package com.vis.business.job.posting;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.ccp.decorators.CcpJsonFieldName;
import com.vis.business.telegram.VisTelegramContact;

/**
 * The contact of a job posting when it is a link (since 2026-12-10): the contact that {@code /salvarVaga} requires
 * ({@link VisTelegramContact#findEmailLinkOrWhatsApp}), only when it is a link and not an e-mail or a number. The only
 * contact accepted in a job posting posted by a user, and the job postings whose contact is a link are the ones a user
 * may report as fake.
 */
public final class VisJobPostingContactLink {

	/** The texts of the rules. */
	enum Constants implements CcpJsonFieldName {
		/** The start of a link. */
		START_OF_A_LINK { public String getValue() { return "(?i)^(?:https?://|www\\.)"; } },
		/** No contact. */
		NONE { public String getValue() { return ""; } },
	}

	/** Finds the start of a link. */
	private static final Pattern START_OF_A_LINK = Pattern.compile(Constants.START_OF_A_LINK.getValue());

	/** Utility class; not instantiable. */
	private VisJobPostingContactLink() {}

	/**
	 * The contact of the job posting when it is a link.
	 * @param text the text of the job posting
	 * @return the link, empty when the contact of the text is not a link or there is none
	 */
	public static String find(String text) {
		String contact = VisTelegramContact.findEmailLinkOrWhatsApp(text);
		Matcher startOfALink = START_OF_A_LINK.matcher(contact);
		boolean notALink = false == startOfALink.find();

		if(notALink) {
			return Constants.NONE.getValue();
		}

		return contact;
	}
}
