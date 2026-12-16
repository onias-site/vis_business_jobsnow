package com.vis.business.job.posting;

import com.vis.business.telegram.VisTelegramContact;

/**
 * The link of a job posting to the site where one applies (since 2026-12-10; {@link VisTelegramContact#findSiteLink}
 * since 2026-12-16, so that an e-mail or a WhatsApp in the text, which came first until then, no longer hides the link):
 * required in a job posting of the screen of the rankings, besides any other contact, and the job postings with a link
 * are the ones a user may report as fake, the support checking the report through it.
 */
public final class VisJobPostingContactLink {

	/** Utility class; not instantiable. */
	private VisJobPostingContactLink() {}

	/**
	 * The link of the job posting to the site where one applies.
	 * @param text the text of the job posting
	 * @return the link, empty when the text has none
	 */
	public static String find(String text) {
		String link = VisTelegramContact.findSiteLink(text);
		return link;
	}
}
