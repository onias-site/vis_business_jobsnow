package com.vis.business.job.posting;

import java.util.List;
import java.util.Locale;

import com.ccp.business.CcpBusiness;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.decorators.CcpTimeDecorator;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.jn.messages.JnEmailHtml;
import com.vis.business.recruiter.resumes.VisRecruiterResumesFields;
import com.vis.entities.VisEntityJobPosting;

/**
 * The values of the monthly e-mail of the job postings to the candidates (since 2026-12-11,
 * {@code VisNotifyCandidateAboutJobPostingsOfTheWeek}) built from the job postings of
 * {@link VisBusinessJobPostingsOfTheLastDays}: how many were found (the subject), the first 10 as cards, each one with
 * the moment of its publishing and its text without links (escaped, line breaks kept, as the tab {@code posts} shows it
 * without its links), and, when more were found, the link to the tab.
 * <p>
 * Input: {@code jobPostings}, {@code language} and {@code frontendUrl}. Output: the input with
 * {@code totalJobPostings}, {@code jobPostingsList} and {@code seeAllJobPostings} (empty when every job posting fits).
 */
public class VisBusinessBuildTheCandidateJobPostingsEmail implements CcpBusiness {

	/** The values of the template. */
	public static enum Fields implements CcpJsonFieldName {
		/** How many job postings were found in the 7 days. */
		totalJobPostings,
		/** The cards of the first job postings, as HTML. */
		jobPostingsList,
		/** The link to the tab, as HTML, or empty. */
		seeAllJobPostings,
	}

	/** The HTML pieces of the cards, with inline styles (the e-mail readers drop the style of the head). */
	static enum Html implements CcpJsonFieldName {
		CARD_START { public String getValue() { return "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" "
				+ "style=\"border-collapse:separate;margin:0 0 16px 0;background:#ffffff;border:1px solid #e3e8ef;border-left:4px solid #1f6feb;border-radius:8px;\">"
				+ "<tr><td style=\"padding:16px 20px;font-family:'Segoe UI',Roboto,Helvetica,Arial,sans-serif;\">"
				+ "<div style=\"font-size:12px;color:#6b7280;letter-spacing:0.02em;margin:0 0 10px 0;\">"; } },
		CARD_MIDDLE { public String getValue() { return "</div><div style=\"font-size:14px;line-height:1.6;color:#1f2937;word-break:break-word;\">"; } },
		CARD_END { public String getValue() { return "</div></td></tr></table>"; } },
		SEE_ALL_START { public String getValue() { return "<table role=\"presentation\" cellpadding=\"0\" cellspacing=\"0\" style=\"margin:8px auto 24px auto;\"><tr>"
				+ "<td style=\"background:#1f6feb;border-radius:6px;\"><a href=\""; } },
		SEE_ALL_MIDDLE { public String getValue() { return "\" target=\"_blank\" style=\"display:inline-block;padding:12px 28px;font-family:'Segoe UI',Roboto,Helvetica,Arial,sans-serif;"
				+ "font-size:15px;font-weight:600;color:#ffffff;text-decoration:none;\">"; } },
		SEE_ALL_END { public String getValue() { return "</a></td></tr></table>"; } },
		TAB_PATH { public String getValue() { return "/meus-dados/vagas?tab=posts"; } },
		EMPTY { public String getValue() { return ""; } },
	}

	/** The most job postings the e-mail shows. */
	public static final int SHOWN = 10;

	/** The single instance: the class keeps no state. */
	public static final VisBusinessBuildTheCandidateJobPostingsEmail INSTANCE = new VisBusinessBuildTheCandidateJobPostingsEmail();

	private VisBusinessBuildTheCandidateJobPostingsEmail() {}

	/**
	 * Builds the values of the e-mail.
	 * @param json the job postings, the language and the address of the front
	 * @return the input with the values of the template
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		List<CcpJsonRepresentation> jobPostings = json.getAsJsonList(VisBusinessJobPostingsOfTheLastDays.Fields.jobPostings);
		String languageName = json.getAsString(JnJsonCommonsFields.language);
		VisCandidateJobPostingsEmailTexts texts = VisCandidateJobPostingsEmailTexts.valueOf(languageName);
		String frontendUrl = json.getAsString(VisRecruiterResumesFields.frontendUrl);
		int total = jobPostings.size();
		int shown = Math.min(total, SHOWN);
		StringBuilder cards = new StringBuilder();
		for (int index = 0; index < shown; index++) {
			CcpJsonRepresentation jobPosting = jobPostings.get(index);
			String card = toCard(jobPosting, index + 1, texts);
			cards.append(card);
		}
		String seeAll = total > SHOWN ? toSeeAll(frontendUrl, total, texts) : Html.EMPTY.getValue();
		String jobPostingsList = cards.toString();
		CcpJsonRepresentation values = json
				.put(Fields.totalJobPostings, total)
				.put(Fields.jobPostingsList, jobPostingsList)
				.put(Fields.seeAllJobPostings, seeAll);
		return values;
	}

	/**
	 * The card of a job posting: the moment of its publishing and its text.
	 * @param jobPosting the job posting, with {@code description} and {@code timestamp}
	 * @param position its position in the e-mail, from 1
	 * @param texts the texts of the language
	 * @return the card, as HTML
	 */
	private static String toCard(CcpJsonRepresentation jobPosting, int position, VisCandidateJobPostingsEmailTexts texts) {
		String description = jobPosting.getAsString(VisEntityJobPosting.Fields.description);
		String trimmedDescription = description.trim();
		String escapedDescription = JnEmailHtml.escape(trimmedDescription);
		Long saving = jobPosting.getAsLongNumber(JnJsonCommonsFields.timestamp);
		CcpTimeDecorator moment = new CcpTimeDecorator(saving);
		String pattern = texts.getMomentPattern();
		Locale locale = texts.getLocale();
		String formattedMoment = moment.getFormattedDateTime(pattern, locale);
		String publishedLine = texts.getPublishedLine(position, formattedMoment);
		String card = Html.CARD_START.getValue() + publishedLine + Html.CARD_MIDDLE.getValue() + escapedDescription + Html.CARD_END.getValue();
		return card;
	}

	/**
	 * The button that leads to the tab with every job posting.
	 * @param frontendUrl the address of the front
	 * @param total how many job postings were found
	 * @param texts the texts of the language
	 * @return the button, as HTML
	 */
	private static String toSeeAll(String frontendUrl, int total, VisCandidateJobPostingsEmailTexts texts) {
		String link = frontendUrl + Html.TAB_PATH.getValue();
		String label = texts.getSeeAll(total);
		String seeAll = Html.SEE_ALL_START.getValue() + link + Html.SEE_ALL_MIDDLE.getValue() + label + Html.SEE_ALL_END.getValue();
		return seeAll;
	}
}
