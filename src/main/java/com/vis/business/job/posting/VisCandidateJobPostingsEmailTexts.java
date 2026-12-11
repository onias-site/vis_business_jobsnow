package com.vis.business.job.posting;

import java.util.Locale;

/**
 * The texts of the monthly e-mail of the job postings to the candidates (since 2026-12-11) that are built for each job
 * posting, in each language of {@code JnLanguage} (same names): the line above each job posting and the link "see all".
 */
public enum VisCandidateJobPostingsEmailTexts {
	/** In Portuguese. */
	portuguese {
		String getPublishedLine(int position, String formattedMoment) {
			return "Vaga " + position + " · publicada em " + formattedMoment;
		}
		String getSeeAll(int total) {
			return "Ver todas as " + total + " vagas";
		}
		String getMomentPattern() {
			return "dd/MM/yyyy 'às' HH:mm";
		}
		Locale getLocale() {
			return Locale.forLanguageTag("pt-BR");
		}
	},
	/** In English. */
	english {
		String getPublishedLine(int position, String formattedMoment) {
			return "Job " + position + " · published on " + formattedMoment;
		}
		String getSeeAll(int total) {
			return "See all " + total + " jobs";
		}
		String getMomentPattern() {
			return "MM/dd/yyyy 'at' HH:mm";
		}
		Locale getLocale() {
			return Locale.US;
		}
	},
	;

	/**
	 * The line above a job posting.
	 * @param position the position of the job posting in the e-mail, from 1
	 * @param formattedMoment the moment of its publishing, already formatted
	 * @return the line
	 */
	abstract String getPublishedLine(int position, String formattedMoment);

	/**
	 * The text of the link to the tab, when there are more job postings than the e-mail shows.
	 * @param total how many job postings were found
	 * @return the text of the link
	 */
	abstract String getSeeAll(int total);

	/** @return the pattern of the moment of the publishing, in the time zone of Brazil */
	abstract String getMomentPattern();

	/** @return the locale of the moment of the publishing */
	abstract Locale getLocale();
}
