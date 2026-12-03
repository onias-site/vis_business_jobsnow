package com.vis.business.recruiter.resumes;

import java.util.ArrayList;
import java.util.List;

import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.especifications.db.bulk.CcpBulkItem;
import com.jn.messages.JnSystemMessage;
import com.jn.utils.JnLanguage;

/**
 * The texts of the table of resumes sent to the recruiters (the e-mail and the "see all" screen): one record of
 * {@code jn_system_message} per item and language, seeded by {@link #getSeeds()}. The {@code {...}} are filled by
 * {@link VisRecruiterResumesFields}.
 */
public enum VisRecruiterResumesTexts implements JnSystemMessage {
	columnWhatMatters("O que importa", "What matters"),
	columnLanguagesAndSkills("Idiomas e habilidades", "Languages and skills"),
	columnJob("Função / papel / emprego / ocupação", "Role / position / job / occupation"),
	columnOtherInformation("Outras Informações", "Other information"),
	columnDatesAndViews("Datas e visualização", "Dates and views"),
	cltClaim("Pretensão Salarial CLT: {value}", "Salary expectation (CLT): {value}"),
	pjClaim("Pretensão Salarial PJ: {value}", "Salary expectation (contractor): {value}"),
	notInformed("Não Informada", "Not informed"),
	negotiableClaim("Pretensões salariais negociáveis: {value}", "Negotiable salary expectations: {value}"),
	yes("Sim", "Yes"),
	no("Não", "No"),
	experience("Experiência em anos: {years} ({level})", "Years of experience: {years} ({level})"),
	seniority_especialista("Especialista", "Specialist"),
	seniority_senior("Senior", "Senior"),
	seniority_pleno("Pleno", "Mid-level"),
	seniority_junior("Junior", "Junior"),
	seniority_estag("Trainee/Estágio", "Trainee/Intern"),
	homeOfficeOnly("Aceita somente homeoffice", "Accepts home office only"),
	moreRegions("+{count} regiões", "+{count} regions"),
	moreSkills("ver as outras {count} habilidades", "see the other {count} skills"),
	resumeType("Tipo do currículo: {value}", "Type of resume: {value}"),
	resumeType_1("Tecnologia da Informação", "Information Technology"),
	resumeType_2("Recrutamento e seleção", "Recruitment and selection"),
	resumeType_3("Nível Superior", "Higher education"),
	resumeType_4("Profissão de nível operacional", "Operational-level profession"),
	lastJob("Última função / papel / emprego / ocupação exercida: {value}", "Last role / position / job / occupation: {value}"),
	desiredJob("Função / papel / emprego / ocupação desejada: {value}", "Desired role / position / job / occupation: {value}"),
	disponibilityInDays("Disponibilidade para novas oportunidades em {days} dias", "Available for new opportunities in {days} days"),
	disponibilityInOneDay("Disponibilidade para novas oportunidades em 1 dia", "Available for new opportunities in 1 day"),
	immediateDisponibility("Disponibilidade imediata para ingressar em novas oportunidades", "Immediately available for new opportunities"),
	noTemporaryJobs("Este perfil não avalia oportunidades temporárias", "This profile does not consider temporary opportunities"),
	temporaryJobMinimum("Mínimo de tempo de projeto aceito por este perfil: {months} meses", "Minimum project length accepted by this profile: {months} months"),
	temporaryJobMinimumOneMonth("Mínimo de tempo de projeto aceito por este perfil: 1 mês", "Minimum project length accepted by this profile: 1 month"),
	travel("Disponibilidade para viagens: {value}", "Available to travel: {value}"),
	pcd("Pessoa com deficiência (PCD): {value}", "Person with disability: {value}"),
	languageFluent("{language} fluente", "{language}, fluent"),
	languageIntermediate("{language} intermediário", "{language}, intermediate"),
	lastView("Sua última visualização: {date}", "Your last view: {date}"),
	neverViewed("Você nunca visualizou este currículo", "You have never viewed this resume"),
	viewResume("Ver currículo", "View resume"),
	insertionDate("Data de inserção: {date}", "Added on: {date}"),
	lastChangeDate("Última alteração: {date}", "Last changed on: {date}"),
	aliasYears("{years} Anos", "{years} Years"),
	// the daily publishing of the positions in the groups of instant messages (since 2026-11-24), html of Telegram
	positionPublishingHeader("<b>ENVIO SEU CURRICULO PARA 2.000 RHS, VAGAS ADERENTES PRA VOCE E SEU CV PRA VAGAS ADERENTES <a href=\"{frontendUrl}/meus-dados/sobre-mim\">BASTA CLICAR AQUI</a></b>",
			"<b>I SEND YOUR RESUME TO 2,000 RECRUITERS, POSITIONS THAT MATCH YOU AND YOUR RESUME TO THE POSITIONS THAT MATCH IT <a href=\"{frontendUrl}/meus-dados/sobre-mim\">JUST CLICK HERE</a></b>"),
	positionPublishingFooter("<b>RECRUTADOR, GRATUITAMENTE ENVIO CURRICULOS CONDIZENTES COM A VAGA QUE VOCE CADASTRAR <a href=\"{frontendUrl}/meu-recrutamento/vagas\">BASTA CLICAR AQUI</a></b>",
			"<b>RECRUITER, FOR FREE I SEND RESUMES THAT MATCH THE POSITION YOU REGISTER <a href=\"{frontendUrl}/meu-recrutamento/vagas\">JUST CLICK HERE</a></b>"),
	positionPublishingTitle("<b>Vaga: {value}</b>", "<b>Position: {value}</b>"),
	positionPublishingArea("Área: {value}", "Area: {value}"),
	positionPublishingSeniority("Senioridades: {value}", "Seniorities: {value}"),
	positionPublishingRegions("Regiões: {value}", "Regions: {value}"),
	// every metropolitan region chosen, with and without the home office (since 2026-12-02)
	positionPublishingAnyRegion("Aceita home office ou qualquer lugar do país", "Accepts home office or anywhere in the country"),
	positionPublishingAnyRegionOnSite("Qualquer lugar do país", "Anywhere in the country"),
	// the description of the position, after the contacts (since 2026-12-02)
	positionPublishingDescription("<b>Descrição da vaga:</b>\n{value}", "<b>Description of the position:</b>\n{value}"),
	positionPublishingHomeOffice("Home office", "Home office"),
	positionPublishingContacts("Contatos:", "Contacts:"),
	positionPublishingContact_whatsapp("WhatsApp: {value}", "WhatsApp: {value}"),
	positionPublishingContact_email("E-mail: {value}", "E-mail: {value}"),
	positionPublishingContact_link("Link: {value}", "Link: {value}"),
	seeAll("Ver todos", "See all"),
	seeAllParagraph("Estes são os {shown} primeiros de {total} currículos. {seeAllLink}", "These are the first {shown} of {total} resumes. {seeAllLink}"),
	// the subject of the e-mail of the resumes of a job posting (since 2026-11-27), by the count of resumes
	jobPostingSubjectOne("currículo encontrado para o anuncio de vaga {firstLine}", "resume found for the job posting {firstLine}"),
	jobPostingSubjectMany("{total} currículos encontrados para o anuncio de vaga {firstLine}", "{total} resumes found for the job posting {firstLine}"),
	// the optional requirements (desired skills) of the position in each row of the e-mails of its resumes (since 2026-12-02)
	desiredSkillsFound("Requisitos opcionais encontrados: {value}", "Optional requirements found: {value}"),
	desiredSkillsNotFound("Requisitos opcionais não encontrados: {value}", "Optional requirements not found: {value}"),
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
	private VisRecruiterResumesTexts(String portuguese, String english) {
		this.portuguese = portuguese;
		this.english = english;
	}

	/** The prefixes of the items chosen by a value of the resume (the seniority and the type of the resume). */
	public static enum Prefixes implements CcpJsonFieldName {
		seniority_,
		resumeType_,
		positionPublishingContact_,
	}

	/**
	 * Finds the item of a value of the resume: {@code seniority_} + the name of the seniority, {@code resumeType_} + the
	 * type of the resume.
	 * @param prefix the prefix of the item
	 * @param value the value of the resume
	 * @return the item
	 */
	public static VisRecruiterResumesTexts of(Prefixes prefix, Object value) {
		String itemName = prefix.name() + value;
		VisRecruiterResumesTexts text = valueOf(itemName);
		return text;
	}

	/**
	 * The seeds of every text, in Portuguese and in English.
	 * @return the records of {@code jn_system_message}
	 */
	public static List<CcpBulkItem> getSeeds() {
		List<CcpBulkItem> seeds = new ArrayList<>();
		VisRecruiterResumesTexts[] texts = values();
		for (VisRecruiterResumesTexts text : texts) {
			List<CcpBulkItem> portugueseSeed = text.toBulkItems(JnLanguage.portuguese, text.portuguese);
			List<CcpBulkItem> englishSeed = text.toBulkItems(JnLanguage.english, text.english);
			seeds.addAll(portugueseSeed);
			seeds.addAll(englishSeed);
		}
		return seeds;
	}
}
