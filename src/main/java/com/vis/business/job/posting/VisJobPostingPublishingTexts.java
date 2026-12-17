package com.vis.business.job.posting;

import java.util.ArrayList;
import java.util.List;

import com.ccp.especifications.db.bulk.CcpBulkItem;
import com.jn.messages.JnSystemMessage;
import com.jn.utils.JnLanguage;

/**
 * The texts of the hourly publishing of the job postings of {@code /saveJobPosting} in the groups of technology of the
 * user bot (since 2026-11-26), html of Telegram: one record of {@code jn_system_message} per item and language, seeded by
 * {@code VisEntityJobPosting}. The {@code {...}} are filled by {@link VisBusinessJobPostingPublishingMessage}.
 */
public enum VisJobPostingPublishingTexts implements JnSystemMessage {
	/**
	 * The header, above the text (since 2026-12-16; the footer, the last paragraph of the message, from 2026-11-27 to
	 * 2026-12-16, and the header before that): since 2026-12-16 the links of the other groups of job postings (interns and
	 * juniors, every area, technology), until then the request to forward the job posting. The name of the item is kept:
	 * it is the key of its records in production.
	 */
	header("Outras vagas\nJr, trainee e estágio: https://t.me/+s9crhLq_tLdhZmU5\nTodas as áreas: https://t.me/+fHU2a0vppVFlZTVh\nTecnologia: https://t.me/joinchat/q_PRgF_18n00NjEx",
			"Other job postings\nJr, trainee and internship: https://t.me/+s9crhLq_tLdhZmU5\nAll areas: https://t.me/+fHU2a0vppVFlZTVh\nTechnology: https://t.me/joinchat/q_PRgF_18n00NjEx"),
	/**
	 * To the candidates: the footer, the last paragraph of the message (since 2026-12-16; the header, above the text, from
	 * 2026-11-27 to 2026-12-16, and below the text before that), with the link of the user
	 * bot, where the candidate receives the job postings on the phone (since 2026-12-04; from 2026-12-01 the link of the tab
	 * Posts of the job postings of the candidate, until then the link of the data of the candidate); since 2026-12-04 a
	 * last line sends who has no Telegram to the tab Posts of the site; since 2026-12-08 a single paragraph that asks whether
	 * searching the group is tiring, with the same two links ("Fale comigo" and "aqui").
	 */
	candidates("<b>É cansativo buscar vagas pro teu perfil neste grupo? <a href=\"https://t.me/onias_site_user_prd_bot\">Fale comigo</a>. Gratuitamente enviamos seu currículo todos os dias a 2 mil emails de rh. Acompanhe as vagas condizentes com as palavras do teu currículo <a href=\"https://onias.site/meus-dados/vagas?tab=posts\">aqui</a></b>",
			"<b>Is it tiring to search this group for job postings that fit your profile? <a href=\"https://t.me/onias_site_user_prd_bot\">Talk to me</a>. For free, we send your resume every day to 2 thousand HR e-mails. Follow the job postings that match the words of your resume <a href=\"https://onias.site/meus-dados/vagas?tab=posts\">here</a></b>"),
	/** To the recruiters, when the job posting found resumes. */
	recruitersWithTheResumes("<b>Recrutador, cadastre vagas e receba currículos exatamente aderentes à sua vaga.\nEsta vaga por exemplo encontrou {resumesCount} currículos (média CLT {avgClt}, média PJ {avgPj}, média de experiência {avgExperience} anos) <a href=\"{linkToShowResumes}\">Ver quais são estes currículos</a></b>",
			"<b>Recruiter, register job postings and receive resumes that fit exactly your job posting.\nThis job posting, for example, found {resumesCount} resumes (average CLT {avgClt}, average contractor {avgPj}, average experience {avgExperience} years) <a href=\"{linkToShowResumes}\">See these resumes</a></b>"),
	/**
	 * To the recruiters, when the job posting found no resume (no link to show them); since 2026-12-17 with the link of the
	 * screen where the recruiter registers job postings.
	 */
	recruiters("<b>Recrutador, cadastre vagas e receba currículos exatamente aderentes à sua vaga, <a href=\"https://onias.site/curriculos/vagas-cadastradas\">clicando aqui</a></b>",
			"<b>Recruiter, register job postings and receive resumes that fit exactly your job posting, <a href=\"https://onias.site/curriculos/vagas-cadastradas\">clicking here</a></b>"),
	/** An average that no resume found informed. */
	notInformed("não informada", "not informed"),
	;

	/** The text in Portuguese. */
	private final String portuguese;

	/** The text in English. */
	private final String english;

	/**
	 * Keeps the texts of the item.
	 * @param portuguese the text in Portuguese
	 * @param english the text in English
	 */
	private VisJobPostingPublishingTexts(String portuguese, String english) {
		this.portuguese = portuguese;
		this.english = english;
	}

	/**
	 * The seeds of every text, in Portuguese and in English.
	 * @return the records of {@code jn_system_message}
	 */
	public static List<CcpBulkItem> getSeeds() {
		List<CcpBulkItem> seeds = new ArrayList<>();
		VisJobPostingPublishingTexts[] texts = values();
		for (VisJobPostingPublishingTexts text : texts) {
			List<CcpBulkItem> portugueseSeed = text.toBulkItems(JnLanguage.portuguese, text.portuguese);
			List<CcpBulkItem> englishSeed = text.toBulkItems(JnLanguage.english, text.english);
			seeds.addAll(portugueseSeed);
			seeds.addAll(englishSeed);
		}
		return seeds;
	}
}
